package uk.gov.hmcts.reform.iahearingsapi.domain.handlers.presubmit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ACTUAL_CASE_HEARING_LENGTH;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDING_JUDGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_JUDGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DATE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_FINISH_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_ID;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_RESULT;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_STAGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_START_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_END;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_START;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PARTICIPANTS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event.RECORD_ATTENDEES_AND_DURATION;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage.ABOUT_TO_SUBMIT;

import java.util.List;
import java.util.UUID;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCase;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.CaseDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.HoursAndMinutes;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.Callback;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingParticipant;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.IdValue;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualDayParty;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualIndividualDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActuals;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActualsData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingOutcome;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingPlanned;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PlannedHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingResult;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingType;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PauseDateTime;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingActualsService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.UpdateHearingPayloadService;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecordAttendeesAndDurationRequestHandlerTest {

    private static final String HEARING_ID = "2000000001";
    private static final String HEARING_DATE = "2023-01-20T10:00:00";
    private static final String HEARING_START_TIME = "10:00";
    private static final String HEARING_FINISH_TIME = "12:30";
    private static final String PART_HEARD_REASON_CODE = "BFA1-court-closure";
    private static final String CANCELLATION_REASON_CODE = "withdraw";

    @Mock
    private Callback<AsylumCase> callback;
    @Mock
    private CaseDetails<AsylumCase> caseDetails;
    @Mock
    private AsylumCase asylumCase;
    @Mock
    private HearingService hearingService;
    @Mock
    private HearingActualsService hearingActualsService;
    @Mock
    private UpdateHearingPayloadService updateHearingPayloadService;
    @Captor
    private ArgumentCaptor<HearingActuals> requestCaptor;

    private RecordAttendeesAndDurationRequestHandler handler;

    @BeforeEach
    void setUp() {
        when(callback.getCaseDetails()).thenReturn(caseDetails);
        when(caseDetails.getCaseData()).thenReturn(asylumCase);
        when(callback.getEvent()).thenReturn(RECORD_ATTENDEES_AND_DURATION);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID)).thenReturn(Optional.of(HEARING_ID));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DATE, String.class)).thenReturn(Optional.of(HEARING_DATE));
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class))
            .thenReturn(Optional.of(HEARING_START_TIME));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class))
            .thenReturn(Optional.of(HEARING_FINISH_TIME));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class))
            .thenReturn(Optional.of(HearingType.SUBSTANTIVE.getLabel()));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class))
            .thenReturn(Optional.of(HearingResult.HEARD.getLabel()));

        handler = new RecordAttendeesAndDurationRequestHandler(
            hearingService,
            hearingActualsService,
            updateHearingPayloadService
        );
    }

    @Test
    void should_send_outcome_and_actual_days_as_hearing_actuals_then_complete() {
        PreSubmitCallbackResponse<AsylumCase> callbackResponse = handler.handle(ABOUT_TO_SUBMIT, callback);

        assertNotNull(callbackResponse);
        assertEquals(asylumCase, callbackResponse.getData());
        verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("2", "30"));
        verify(asylumCase, never()).write(eq(ATTENDING_JUDGE), any());
        InOrder inOrder = inOrder(hearingActualsService);
        inOrder.verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        inOrder.verify(hearingActualsService).completeHearingActuals(HEARING_ID);
        verifyNoMoreInteractions(hearingActualsService);
        verifyNoInteractions(hearingService);
        verifyNoInteractions(updateHearingPayloadService);

        HearingActuals hearingActuals = requestCaptor.getValue();
        HearingOutcome hearingOutcome = hearingActuals.getHearingOutcome();
        assertEquals("BFA1-SUB", hearingOutcome.getHearingType());
        assertEquals("COMPLETED", hearingOutcome.getHearingResult());
        assertFalse(hearingOutcome.isHearingFinalFlag());
        assertEquals("2023-01-20", hearingOutcome.getHearingResultDate());
        assertEquals(1, hearingActuals.getActualHearingDays().size());
        ActualHearingDay actualHearingDay = hearingActuals.getActualHearingDays().iterator().next();
        assertEquals("2023-01-20", actualHearingDay.getHearingDate());
        assertEquals("2023-01-20T10:00:00", actualHearingDay.getHearingStartTime());
        assertEquals("2023-01-20T12:30:00", actualHearingDay.getHearingEndTime());
        assertTrue(actualHearingDay.getPauseDateTimes().isEmpty());
        assertFalse(actualHearingDay.isNotRequired());
    }

    @Test
    void should_send_not_required_false_when_hearing_day_was_required() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertFalse(actualHearingDay.isNotRequired());
        assertEquals("2023-01-20T10:00:00", actualHearingDay.getHearingStartTime());
        assertEquals("2023-01-20T12:30:00", actualHearingDay.getHearingEndTime());
    }

    @Test
    void should_send_not_required_true_without_times_when_hearing_day_was_not_required() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.NO));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class)).thenReturn(Optional.of("10:25"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class)).thenReturn(Optional.of("10:35"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        verify(hearingActualsService).completeHearingActuals(HEARING_ID);
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertTrue(actualHearingDay.isNotRequired());
        assertEquals("2023-01-20", actualHearingDay.getHearingDate());
        assertNull(actualHearingDay.getHearingStartTime());
        assertNull(actualHearingDay.getHearingEndTime());
        assertTrue(actualHearingDay.getPauseDateTimes().isEmpty());
    }

    @Test
    void should_send_participants_as_actual_day_parties() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS)).thenReturn(Optional.of(List.of(
            new IdValue<>("1", participant("p1", "John", "Smith", "APEL", "VID", null, YesOrNo.YES,
                null)),
            new IdValue<>("2", participant("p2", "Jane", "Doe", "LR", "INTER", "Law Firm", YesOrNo.YES,
                null)),
            new IdValue<>("3", participant("p3", null, null, "RESP", "NA", "Home Office", YesOrNo.YES, null)),
            new IdValue<>("4", participant(null, "Ann", "Lee", "WITN", "TEL", " ", null, "APEL")),
            new IdValue<>("5", participant(null, "Bob", "Ray", "LR", "VID", null, null, "RESP")),
            new IdValue<>("6", participant(null, "Eve", "Moss", "LGRP", "VID", null, null, "WITN")),
            new IdValue<>("7", participant(null, "Tom", "Hart", "WITN", "TEL", null, null, null))
        )));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        List<ActualDayParty> parties = actualHearingDay.getActualDayParties();

        List<String> addedIds = parties.subList(3, 7).stream().map(ActualDayParty::getActualPartyId).toList();
        addedIds.forEach(id -> assertEquals(id, UUID.fromString(id).toString()));
        assertEquals(4, new HashSet<>(addedIds).size());
        assertEquals("p1", parties.get(3).getRepresentedParty());
        assertEquals("p3", parties.get(4).getRepresentedParty());
        assertEquals(addedIds.get(0), parties.get(5).getRepresentedParty());

        parties.subList(3, 7).forEach(party -> party.setActualPartyId(null));
        parties.subList(3, 6).forEach(party -> party.setRepresentedParty(null));
        assertEquals(List.of(
            ActualDayParty.builder().actualPartyId("p1").partyRole("APEL")
                .individualDetails(new ActualIndividualDetails("John", "Smith"))
                .partyChannelSubType("VID").didNotAttendFlag(false).build(),
            ActualDayParty.builder().actualPartyId("p2").partyRole("LGRP")
                .individualDetails(new ActualIndividualDetails("Jane", "Doe"))
                .actualOrganisationName("Law Firm")
                .partyChannelSubType("INTER").didNotAttendFlag(false).build(),
            ActualDayParty.builder().actualPartyId("p3").partyRole("RESP")
                .actualOrganisationName("Home Office")
                .partyChannelSubType("NA").didNotAttendFlag(true).build(),
            ActualDayParty.builder().partyRole("WITN")
                .individualDetails(new ActualIndividualDetails("Ann", "Lee"))
                .partyChannelSubType("TEL").didNotAttendFlag(false).build(),
            ActualDayParty.builder().partyRole("LGRP")
                .individualDetails(new ActualIndividualDetails("Bob", "Ray"))
                .partyChannelSubType("VID").didNotAttendFlag(false).build(),
            ActualDayParty.builder().partyRole("LGRP")
                .individualDetails(new ActualIndividualDetails("Eve", "Moss"))
                .partyChannelSubType("VID").didNotAttendFlag(false).build(),
            ActualDayParty.builder().partyRole("WITN")
                .individualDetails(new ActualIndividualDetails("Tom", "Hart"))
                .partyChannelSubType("TEL").didNotAttendFlag(false).build()
        ), parties);
    }

    @Test
    void should_not_send_represented_party_when_no_attendee_has_selected_role() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS)).thenReturn(Optional.of(List.of(
            new IdValue<>("1", participant("p1", "John", "Smith", "APEL", "VID", null, YesOrNo.YES, null)),
            new IdValue<>("2", participant(null, "Ann", "Lee", "LGRP", "TEL", null, null, "RESP"))
        )));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertNull(actualHearingDay.getActualDayParties().get(1).getRepresentedParty());
    }

    @Test
    void should_send_sub_channel_selected_from_ref_data_list() {
        HearingParticipant notSelected = participant(null, "Ann", "Lee", "WITN", null, null, null, null);
        notSelected.setAttendanceType(new DynamicList(new Value(" ", ""), List.of(new Value("TELCVP", "CVP"))));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS)).thenReturn(Optional.of(List.of(
            new IdValue<>("1", participant("p1", "John", "Smith", "APEL", "VIDCVP", null, YesOrNo.YES, null)),
            new IdValue<>("2", participant("p2", "Jane", "Doe", "WITN", "NA", null, YesOrNo.YES, null)),
            new IdValue<>("3", notSelected)
        )));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        List<ActualDayParty> parties =
            requestCaptor.getValue().getActualHearingDays().iterator().next().getActualDayParties();
        assertEquals(Arrays.asList("VIDCVP", "NA", null),
            parties.stream().map(ActualDayParty::getPartyChannelSubType).toList());
        assertEquals(List.of(false, true, false),
            parties.stream().map(ActualDayParty::getDidNotAttendFlag).toList());
    }

    private static DynamicList code(String code) {
        return code == null ? null : new DynamicList(new Value(code, code), List.of());
    }

    private static HearingParticipant participant(String partyId, String firstName, String lastName, String role,
                                                  String attendanceType, String organisation, YesOrNo prefilled,
                                                  String representedParty) {
        return HearingParticipant.builder()
            .partyId(partyId)
            .firstName(firstName)
            .lastName(lastName)
            .role(code(role))
            .attendanceType(code(attendanceType))
            .organisation(organisation)
            .prefilled(prefilled)
            .representedParty(code(representedParty))
            .build();
    }

    @Test
    void should_send_no_actual_day_parties_when_no_participants() {
        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertTrue(actualHearingDay.getActualDayParties().isEmpty());
    }

    @Test
    void should_send_pause_when_paused_time_is_required() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class)).thenReturn(Optional.of("10:25"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class)).thenReturn(Optional.of("10:35"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertEquals(List.of(new PauseDateTime("2023-01-20T10:25:00", "2023-01-20T10:35:00")),
            actualHearingDay.getPauseDateTimes());
    }

    @Test
    void should_not_send_pauses_when_paused_time_is_not_required() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.NO));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class)).thenReturn(Optional.of("10:25"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class)).thenReturn(Optional.of("10:35"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertTrue(actualHearingDay.getPauseDateTimes().isEmpty());
    }

    @Test
    void should_send_no_pauses_when_paused_time_is_required_but_none_entered() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class)).thenReturn(Optional.empty());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertTrue(actualHearingDay.getPauseDateTimes().isEmpty());
    }

    @Test
    void should_map_hearing_stage_and_result_labels_to_hmc_values() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class))
            .thenReturn(Optional.of(HearingType.CMR.getLabel()));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class))
            .thenReturn(Optional.of(HearingResult.ADJOURNED.getLabel()));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingOutcome hearingOutcome = requestCaptor.getValue().getHearingOutcome();
        assertEquals("BFA1-CMR", hearingOutcome.getHearingType());
        assertEquals("ADJOURNED", hearingOutcome.getHearingResult());
    }

    @Test
    void should_accept_hmc_hearing_type_code_as_hearing_stage_and_write_it_back() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class))
            .thenReturn(Optional.of("BFA1-SUB"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        assertEquals("BFA1-SUB", requestCaptor.getValue().getHearingOutcome().getHearingType());
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-SUB");
    }

    @Test
    void should_use_and_write_planned_hearing_type_as_hearing_stage_when_stage_is_missing() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        givenPlannedHearingType("BFA1-CMR");

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        assertEquals("BFA1-CMR", requestCaptor.getValue().getHearingOutcome().getHearingType());
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-CMR");
    }

    @Test
    void should_set_hearing_type_to_none_and_leave_result_null_when_stage_and_result_are_missing() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class)).thenReturn(Optional.empty());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingOutcome hearingOutcome = requestCaptor.getValue().getHearingOutcome();
        assertEquals("None", hearingOutcome.getHearingType());
        assertNull(hearingOutcome.getHearingResult());
        assertNull(hearingOutcome.getHearingResultReasonType());
    }

    @Test
    void should_set_hearing_type_to_none_and_leave_result_null_when_stage_and_result_are_unknown() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class))
            .thenReturn(Optional.of("SUBSTANTIVE"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class)).thenReturn(Optional.of("HEARD"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingOutcome hearingOutcome = requestCaptor.getValue().getHearingOutcome();
        assertEquals("None", hearingOutcome.getHearingType());
        assertNull(hearingOutcome.getHearingResult());
        assertNull(hearingOutcome.getHearingResultReasonType());
    }

    @Test
    void should_set_part_heard_reason_as_result_reason_type_when_part_heard() {
        givenHearingResult(HearingResult.ADJOURNED);
        givenReason(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, PART_HEARD_REASON_CODE);
        givenReason(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, CANCELLATION_REASON_CODE);

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingOutcome hearingOutcome = requestCaptor.getValue().getHearingOutcome();
        assertEquals("ADJOURNED", hearingOutcome.getHearingResult());
        assertEquals(PART_HEARD_REASON_CODE, hearingOutcome.getHearingResultReasonType());
    }

    @Test
    void should_set_cancellation_reason_as_result_reason_type_when_withdrawn() {
        givenHearingResult(HearingResult.CANCELLED);
        givenReason(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, PART_HEARD_REASON_CODE);
        givenReason(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, CANCELLATION_REASON_CODE);

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingOutcome hearingOutcome = requestCaptor.getValue().getHearingOutcome();
        assertEquals("CANCELLED", hearingOutcome.getHearingResult());
        assertEquals(CANCELLATION_REASON_CODE, hearingOutcome.getHearingResultReasonType());
    }

    @ParameterizedTest
    @EnumSource(value = HearingResult.class, names = {"ADJOURNED", "CANCELLED"})
    void should_leave_result_reason_type_null_when_reason_is_missing(HearingResult hearingResult) {
        givenHearingResult(hearingResult);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON)).thenReturn(Optional.empty());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        assertNull(requestCaptor.getValue().getHearingOutcome().getHearingResultReasonType());
    }

    @Test
    void should_ignore_reasons_when_heard() {
        givenReason(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, PART_HEARD_REASON_CODE);
        givenReason(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, CANCELLATION_REASON_CODE);

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        assertNull(requestCaptor.getValue().getHearingOutcome().getHearingResultReasonType());
    }

    @Test
    void should_take_hearing_date_from_first_planned_day_when_not_in_case_data() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DATE, String.class)).thenReturn(Optional.empty());
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingDays(List.of(
                PlannedHearingDay.builder().plannedStartTime("2023-02-15T09:30:00").build(),
                PlannedHearingDay.builder().plannedStartTime("2023-02-16T09:30:00").build()
            )).build())
            .build());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingActuals hearingActuals = requestCaptor.getValue();
        assertEquals("2023-02-15", hearingActuals.getHearingOutcome().getHearingResultDate());
        ActualHearingDay actualHearingDay = hearingActuals.getActualHearingDays().iterator().next();
        assertEquals("2023-02-15", actualHearingDay.getHearingDate());
        assertEquals("2023-02-15T10:00:00", actualHearingDay.getHearingStartTime());
        assertEquals("2023-02-15T12:30:00", actualHearingDay.getHearingEndTime());
    }

    @Test
    void should_use_empty_dates_and_times_when_hearing_date_is_missing() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DATE, String.class)).thenReturn(Optional.empty());
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingDays(List.of()).build())
            .build());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        HearingActuals hearingActuals = requestCaptor.getValue();
        assertEquals("", hearingActuals.getHearingOutcome().getHearingResultDate());
        ActualHearingDay actualHearingDay = hearingActuals.getActualHearingDays().iterator().next();
        assertEquals("", actualHearingDay.getHearingDate());
        assertEquals("", actualHearingDay.getHearingStartTime());
        assertEquals("", actualHearingDay.getHearingEndTime());
    }

    @Test
    void should_use_empty_start_and_end_times_when_times_are_missing() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.empty());

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertEquals("2023-01-20", actualHearingDay.getHearingDate());
        assertEquals("", actualHearingDay.getHearingStartTime());
        assertEquals("", actualHearingDay.getHearingEndTime());
    }

    @Test
    void should_accept_hours_only_times() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("10"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("13"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class)).thenReturn(Optional.of("11"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class)).thenReturn(Optional.of("11:30"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertEquals("2023-01-20T10:00:00", actualHearingDay.getHearingStartTime());
        assertEquals("2023-01-20T13:00:00", actualHearingDay.getHearingEndTime());
        assertEquals(List.of(new PauseDateTime("2023-01-20T11:00:00", "2023-01-20T11:30:00")),
            actualHearingDay.getPauseDateTimes());
    }

    @Test
    void should_accept_single_digit_hours() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("9"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("9:45"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).updateHearingActuals(requestCaptor.capture(), eq(HEARING_ID));
        ActualHearingDay actualHearingDay = requestCaptor.getValue().getActualHearingDays().iterator().next();
        assertEquals("2023-01-20T09:00:00", actualHearingDay.getHearingStartTime());
        assertEquals("2023-01-20T09:45:00", actualHearingDay.getHearingEndTime());
    }

    @Test
    void should_populate_hearing_length_and_judge_for_substantive_hearing_after_submitting_actuals() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("10:00"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("11:20"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of(" Judge Smith "));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        InOrder inOrder = inOrder(hearingActualsService, asylumCase);
        inOrder.verify(hearingActualsService).updateHearingActuals(any(), eq(HEARING_ID));
        inOrder.verify(hearingActualsService).completeHearingActuals(HEARING_ID);
        inOrder.verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("1", "20"));
        inOrder.verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
    }

    @Test
    void should_derive_hearing_length_from_hours_only_and_single_digit_times() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("9"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("9:45"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("0", "45"));
    }

    @Test
    void should_populate_hearing_length_and_judge_for_cmr_hearing_after_submitting_actuals() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class))
            .thenReturn(Optional.of(HearingType.CMR.getLabel()));
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("10:00"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("10:40"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of(" Judge Smith "));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        InOrder inOrder = inOrder(hearingActualsService, asylumCase);
        inOrder.verify(hearingActualsService).updateHearingActuals(any(), eq(HEARING_ID));
        inOrder.verify(hearingActualsService).completeHearingActuals(HEARING_ID);
        inOrder.verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("0", "40"));
        inOrder.verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
        verify(hearingActualsService, never()).getHearingActuals(HEARING_ID);
    }

    @Test
    void should_populate_hearing_length_and_judge_when_stage_is_missing_but_hmc_hearing_is_substantive() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));
        givenPlannedHearingType("BFA1-SUB");

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("2", "30"));
        verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
    }

    @Test
    void should_populate_hearing_length_and_judge_when_stage_is_unknown_but_hmc_hearing_is_substantive() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.of("BFA1-SUB"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));
        givenPlannedHearingType("BFA1-SUB");

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("2", "30"));
        verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
    }

    @Test
    void should_populate_hearing_length_and_judge_when_stage_is_missing_but_hmc_hearing_is_cmr() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));
        givenPlannedHearingType("BFA1-CMR");

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase).write(ACTUAL_CASE_HEARING_LENGTH, new HoursAndMinutes("2", "30"));
        verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
    }

    @Test
    void should_not_change_hearing_length_and_judge_when_stage_is_missing_and_hmc_hearing_is_not_substantive_or_cmr() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));
        givenPlannedHearingType("BFA1-COS");

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(hearingActualsService).completeHearingActuals(HEARING_ID);
        verify(asylumCase, never()).write(eq(ACTUAL_CASE_HEARING_LENGTH), any());
        verify(asylumCase, never()).write(eq(ATTENDING_JUDGE), any());
        verify(asylumCase, never()).clear(any());
    }

    @Test
    void should_not_change_hearing_length_and_judge_when_stage_is_missing_and_hmc_returns_no_actuals() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class)).thenReturn(Optional.empty());
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(null);

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase, never()).write(eq(ACTUAL_CASE_HEARING_LENGTH), any());
        verify(asylumCase, never()).write(eq(ATTENDING_JUDGE), any());
    }

    private void givenPlannedHearingType(String plannedHearingType) {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingType(plannedHearingType).build())
            .build());
    }

    @Test
    void should_only_populate_judge_when_hearing_day_was_not_required() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.NO));
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class))
            .thenReturn(Optional.of("Judge Smith"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase, never()).write(eq(ACTUAL_CASE_HEARING_LENGTH), any());
        verify(asylumCase).write(ATTENDING_JUDGE, "Judge Smith");
    }

    @Test
    void should_not_populate_hearing_length_when_times_are_missing_or_finish_is_before_start() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class)).thenReturn(Optional.of("12:00"));
        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of("11:00"));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        when(asylumCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class)).thenReturn(Optional.of(""));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase, never()).write(eq(ACTUAL_CASE_HEARING_LENGTH), any());
    }

    @Test
    void should_not_populate_judge_when_blank() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_JUDGE, String.class)).thenReturn(Optional.of("  "));

        handler.handle(ABOUT_TO_SUBMIT, callback);

        verify(asylumCase, never()).write(eq(ATTENDING_JUDGE), any());
    }

    @Test
    void should_not_update_hearing_actuals_when_no_hearing_id() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID)).thenReturn(Optional.empty());

        PreSubmitCallbackResponse<AsylumCase> callbackResponse = handler.handle(ABOUT_TO_SUBMIT, callback);

        assertEquals(asylumCase, callbackResponse.getData());
        verifyNoInteractions(hearingActualsService);
        verify(asylumCase, never()).write(any(), any());
    }

    @Test
    void handling_should_throw_if_cannot_actually_handle() {
        when(callback.getEvent()).thenReturn(Event.LIST_CASE);

        assertThatThrownBy(() -> handler.handle(ABOUT_TO_SUBMIT, callback))
            .hasMessage("Cannot handle callback")
            .isExactlyInstanceOf(IllegalStateException.class);
    }

    @Test
    void it_can_only_handle_callback_for_target_event_and_stage() {
        for (Event event : Event.values()) {
            when(callback.getEvent()).thenReturn(event);

            for (PreSubmitCallbackStage callbackStage : PreSubmitCallbackStage.values()) {
                boolean canHandle = handler.canHandle(callbackStage, callback);

                if (callbackStage == ABOUT_TO_SUBMIT && event == RECORD_ATTENDEES_AND_DURATION) {
                    assertTrue(canHandle);
                } else {
                    assertFalse(canHandle);
                }
            }
        }
    }

    @Test
    void should_not_allow_null_arguments() {
        assertThatThrownBy(() -> handler.canHandle(null, callback))
            .hasMessage("callbackStage must not be null")
            .isExactlyInstanceOf(NullPointerException.class);

        assertThatThrownBy(() -> handler.canHandle(ABOUT_TO_SUBMIT, null))
            .hasMessage("callback must not be null")
            .isExactlyInstanceOf(NullPointerException.class);
    }

    private void givenHearingResult(HearingResult hearingResult) {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class))
            .thenReturn(Optional.of(hearingResult.getLabel()));
    }

    private void givenReason(AsylumCaseFieldDefinition field, String code) {
        Value value = new Value(code, code + " label");
        DynamicList reason = new DynamicList(value, List.of(value));
        when(asylumCase.read(field)).thenReturn(Optional.of(reason));
        when(asylumCase.read(field, DynamicList.class)).thenReturn(Optional.of(reason));
    }
}
