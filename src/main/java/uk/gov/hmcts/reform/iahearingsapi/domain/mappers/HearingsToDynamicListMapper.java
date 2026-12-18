package uk.gov.hmcts.reform.iahearingsapi.domain.mappers;

import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus.ADJOURNED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus.CANCELLED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus.COMPLETED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.utils.HearingsUtils.convertFromUTC;

import com.google.common.base.Strings;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.CaseHearing;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingType;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingsGetResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.utils.HearingsUtils;

public class HearingsToDynamicListMapper {

    public static DynamicList map(HearingsGetResponse hearings) {
        return map(hearings, EnumSet.complementOf(EnumSet.of(COMPLETED, CANCELLED, ADJOURNED)));
    }

    public static DynamicList map(HearingsGetResponse hearings, Set<HmcStatus> statuses) {
        return map(hearings, statuses, HearingType.SUBSTANTIVE);
    }

    public static DynamicList map(HearingsGetResponse hearings, Set<HmcStatus> statuses, HearingType hearingType) {
        return map(hearings, statuses, Set.of(hearingType));
    }

    public static DynamicList map(
        HearingsGetResponse hearings,
        Set<HmcStatus> statuses,
        Set<HearingType> hearingTypes
    ) {
        Set<String> hearingTypeKeys = hearingTypes.stream().map(HearingType::getKey).collect(Collectors.toSet());

        List<Value> hearingValues = hearings == null ? Collections.emptyList() : hearings.getCaseHearings()
            .stream()
            .filter(hearing -> hearingTypeKeys.contains(hearing.getHearingType()))
            .filter(hearing -> statuses.contains(hearing.getHmcStatus()))
            .map(hearing -> new Value(hearing.getHearingRequestId(), mapHearingLabel(hearing)))
            .filter(value -> !Strings.isNullOrEmpty(value.getLabel()))
            .collect(Collectors.toList());

        return new DynamicList(new Value("", ""), hearingValues);
    }

    private static String mapHearingLabel(CaseHearing caseHearing) {
        return switch (caseHearing.getHmcStatus()) {
            case AWAITING_LISTING ->
                caseHearing.getHearingTypeDescription()
                    + " (Waiting to be listed)";
            case LISTED, AWAITING_ACTUALS, COMPLETED, CANCELLED, ADJOURNED ->
                getListedAndAwaitingHearingDetailsDescription(caseHearing);
            case UPDATE_SUBMITTED ->
                caseHearing.getHearingTypeDescription()
                    + " (Update requested)";
            default -> null;
        };
    }

    private static String getListedAndAwaitingHearingDetailsDescription(CaseHearing caseHearing) {
        if (caseHearing.getHearingDaySchedule() != null
            && !caseHearing.getHearingDaySchedule().isEmpty()) {
            return caseHearing.getHearingTypeDescription()
                   + statusDescription(caseHearing.getHmcStatus())
                   + " - " + HearingsUtils.convertToLocalStringFormat(convertFromUTC(caseHearing
                                                                                 .getHearingDaySchedule()
                                                                                 .getFirst()
                                                                                 .getHearingStartDateTime()));
        } else {
            return null;
        }
    }

    private static String statusDescription(HmcStatus hmcStatus) {
        return switch (hmcStatus) {
            case AWAITING_ACTUALS -> " (Awaiting hearing details)";
            case COMPLETED -> " (Completed)";
            case CANCELLED -> " (Cancelled)";
            case ADJOURNED -> " (Adjourned)";
            default -> " (Listed)";
        };
    }
}
