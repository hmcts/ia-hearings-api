package uk.gov.hmcts.reform.iahearingsapi.domain.handlers.presubmit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCase;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.Callback;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingsGetResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingType;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.handlers.PreSubmitCallbackHandler;
import uk.gov.hmcts.reform.iahearingsapi.domain.mappers.HearingsToDynamicListMapper;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingService;

import java.util.Objects;
import java.util.Set;

import static java.util.Objects.requireNonNull;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING;

@Component
@Slf4j
@RequiredArgsConstructor
public class RecordAttendeesAndDurationPreparer implements PreSubmitCallbackHandler<AsylumCase> {

    private final HearingService hearingService;

    @Override
    public boolean canHandle(PreSubmitCallbackStage callbackStage, Callback<AsylumCase> callback) {

        requireNonNull(callbackStage, "callbackStage must not be null");
        requireNonNull(callback, "callback must not be null");

        return callbackStage == PreSubmitCallbackStage.ABOUT_TO_START && Objects.equals(
            Event.RECORD_ATTENDEES_AND_DURATION,
            callback.getEvent()
        );
    }

    @Override
    public PreSubmitCallbackResponse<AsylumCase> handle(
        PreSubmitCallbackStage callbackStage,
        Callback<AsylumCase> callback) {

        if (!canHandle(callbackStage, callback)) {
            throw new IllegalStateException("Cannot handle callback");
        }

        HearingsGetResponse hearings = hearingService.getHearings(callback.getCaseDetails().getId());
        AsylumCase asylumCase = callback.getCaseDetails().getCaseData();

        asylumCase.write(
            ATTENDEES_AND_DURATION_HEARING,
            HearingsToDynamicListMapper.map(
                hearings,
                Set.of(HmcStatus.AWAITING_ACTUALS, HmcStatus.COMPLETED, HmcStatus.CANCELLED, HmcStatus.ADJOURNED),
                Set.of(HearingType.SUBSTANTIVE, HearingType.CASE_MANAGEMENT_REVIEW)
            )
        );
        return new PreSubmitCallbackResponse<>(asylumCase);
    }
}
