package uk.gov.hmcts.reform.iahearingsapi.domain.handlers.presubmit.bail;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_CASE_REFERENCE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_DATE_OF_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_FINISH_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DATE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_ID;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_METHODS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_RESULT;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_STAGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_PAPER_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_END;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_START;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCaseFieldDefinition.ATTENDEES_AND_DURATION_START_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage.MID_EVENT;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.BailCase;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.CaseDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.Callback;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingGetResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActuals;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActualsData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingOutcome;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingPlanned;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PauseDateTime;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PlannedHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingActualsService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingService;
import uk.gov.hmcts.reform.iahearingsapi.infrastructure.clients.model.hmc.HearingDetails;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecordAttendeesAndDurationHearingSelectedMidEventHandlerTest {

    private static final long CASE_ID = 1234L;
    private static final String HEARING_ID = "2000001";
    private static final String PAGE_ID = "selectHearingRecordAttendeesAndDuration";
    private static final String DAY_ONE = "2026-11-02T10:00:00";
    private static final String DAY_TWO = "2026-11-03T10:00:00";

    @Mock
    private Callback<BailCase> callback;
    @Mock
    private CaseDetails<BailCase> caseDetails;
    @Mock
    private HearingService hearingService;
    @Mock
    private HearingActualsService hearingActualsService;
    @Mock
    private HearingGetResponse hearingGetResponse;
    @Mock
    private HearingDetails hearingDetails;

    private final BailCase bailCase = new BailCase();
    private RecordAttendeesAndDurationHearingSelectedMidEventHandler handler;

    @BeforeEach
    void setUp() {
        when(callback.getCaseDetails()).thenReturn(caseDetails);
        when(callback.getEvent()).thenReturn(Event.RECORD_ATTENDEES_AND_DURATION);
        when(callback.getPageId()).thenReturn(PAGE_ID);
        when(caseDetails.getId()).thenReturn(CASE_ID);
        when(caseDetails.getCaseData()).thenReturn(bailCase);
        when(hearingService.getHearing(HEARING_ID)).thenReturn(hearingGetResponse);
        when(hearingGetResponse.getHearingDetails()).thenReturn(hearingDetails);
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("INTER", "VID"));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(actuals(DAY_ONE, DAY_TWO));

        bailCase.write(ATTENDEES_AND_DURATION_HEARING, selected(HEARING_ID));

        handler = new RecordAttendeesAndDurationHearingSelectedMidEventHandler(hearingService, hearingActualsService);
    }

    @Test
    void should_write_the_selected_hearing_details() {
        handler.handle(MID_EVENT, callback);

        assertEquals("1234", bailCase.read(ATTENDEES_AND_DURATION_CASE_REFERENCE, String.class).orElseThrow());
        assertEquals(HEARING_ID, bailCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class).orElseThrow());
        assertEquals(DAY_ONE, bailCase.read(ATTENDEES_AND_DURATION_HEARING_DATE, String.class).orElseThrow());
        assertEquals(
            "2 November 2026, 10:00",
            bailCase.read(ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY, String.class).orElseThrow()
        );
        assertEquals("No", bailCase.read(ATTENDEES_AND_DURATION_PAPER_HEARING, String.class).orElseThrow());
        assertEquals(
            "In Person, Video",
            bailCase.read(ATTENDEES_AND_DURATION_HEARING_METHODS, String.class).orElseThrow()
        );

        DynamicList dates = bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow();
        assertEquals(List.of(DAY_ONE, DAY_TWO), dates.getListItems().stream().map(Value::getCode).toList());
        assertEquals("", dates.getValue().getCode());
    }

    @Test
    void should_prefill_recorded_actuals_of_a_completed_hearing_for_editing() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedActuals(
            HearingOutcome.builder()
                .hearingType("BFA1-BAI").hearingResult("ADJOURNED").hearingResultReasonType("judge-unwell").build(),
            ActualHearingDay.builder()
                .hearingDate("2026-11-03")
                .hearingStartTime("2026-11-03T09:45:00")
                .hearingEndTime("2026-11-03T12:15:00")
                .pauseDateTimes(List.of(new PauseDateTime("2026-11-03T10:30:00", "2026-11-03T10:45:00")))
                .notRequired(false)
                .build()
        ));

        handler.handle(MID_EVENT, callback);

        assertEquals("BFA1-BAI", bailCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class).orElseThrow());
        assertEquals("ADJOURNED", bailCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class).orElseThrow());
        assertEquals(
            "judge-unwell",
            bailCase.read(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, DynamicList.class)
                .orElseThrow().getValue().getCode()
        );
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, DynamicList.class).isEmpty());
        assertEquals(
            DAY_TWO,
            bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow().getValue().getCode()
        );
        assertEquals(
            YesOrNo.YES, bailCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class).orElseThrow());
        assertEquals("09:45", bailCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class).orElseThrow());
        assertEquals("12:15", bailCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class).orElseThrow());
        assertEquals(
            YesOrNo.YES, bailCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class).orElseThrow());
        assertEquals("10:30", bailCase.read(ATTENDEES_AND_DURATION_PAUSE_START, String.class).orElseThrow());
        assertEquals("10:45", bailCase.read(ATTENDEES_AND_DURATION_PAUSE_END, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, String.class).orElseThrow());
    }

    @Test
    void should_prefill_cancelled_hearing_day_that_was_not_required() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedActuals(
            HearingOutcome.builder()
                .hearingType("BFA1-BAI").hearingResult("CANCELLED").hearingResultReasonType("withdrawn").build(),
            ActualHearingDay.builder().hearingDate("2026-11-02").notRequired(true).build()
        ));

        handler.handle(MID_EVENT, callback);

        assertEquals("CANCELLED", bailCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class).orElseThrow());
        assertEquals(
            "withdrawn",
            bailCase.read(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, DynamicList.class)
                .orElseThrow().getValue().getCode()
        );
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, DynamicList.class).isEmpty());
        assertEquals(
            DAY_ONE,
            bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow().getValue().getCode()
        );
        assertEquals(
            YesOrNo.NO, bailCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class).orElseThrow());
        assertEquals(
            YesOrNo.NO, bailCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class).orElseThrow());
    }

    @Test
    void should_prefill_planned_hearing_type_and_blank_fields_when_hearing_has_no_actuals() {
        HearingActualsData actuals = actuals(DAY_ONE, DAY_TWO);
        actuals.getHearingPlanned().setPlannedHearingType("BFA1-BAI");
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(actuals);

        handler.handle(MID_EVENT, callback);

        assertEquals("BFA1-BAI", bailCase.read(ATTENDEES_AND_DURATION_HEARING_STAGE, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_FINISH_TIME, String.class).orElseThrow());
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.class).isEmpty());
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.class).isEmpty());
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, DynamicList.class).isEmpty());
    }

    @Test
    void should_keep_entered_details_when_coming_back_for_the_same_hearing() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedActuals(
            HearingOutcome.builder().hearingType("BFA1-BAI").hearingResult("COMPLETED").build(),
            ActualHearingDay.builder().hearingDate("2026-11-02")
                .hearingStartTime("2026-11-02T09:45:00").hearingEndTime("2026-11-02T12:15:00").build()
        ));
        handler.handle(MID_EVENT, callback);
        bailCase.write(ATTENDEES_AND_DURATION_HEARING_RESULT, "ADJOURNED");
        bailCase.write(ATTENDEES_AND_DURATION_START_TIME, "10:00");

        handler.handle(MID_EVENT, callback);

        assertEquals("ADJOURNED", bailCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class).orElseThrow());
        assertEquals("10:00", bailCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class).orElseThrow());
        assertEquals(
            DAY_ONE,
            bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow().getValue().getCode()
        );
    }

    @Test
    void should_prefill_recorded_actuals_when_a_different_hearing_is_selected() {
        bailCase.write(ATTENDEES_AND_DURATION_HEARING_ID, "another-hearing");
        bailCase.write(ATTENDEES_AND_DURATION_START_TIME, "08:00");
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedActuals(
            HearingOutcome.builder().hearingType("BFA1-BAI").hearingResult("COMPLETED").build(),
            ActualHearingDay.builder().hearingDate("2026-11-02")
                .hearingStartTime("2026-11-02T09:45:00").hearingEndTime("2026-11-02T12:15:00").build()
        ));

        handler.handle(MID_EVENT, callback);

        assertEquals("09:45", bailCase.read(ATTENDEES_AND_DURATION_START_TIME, String.class).orElseThrow());
        assertEquals("COMPLETED", bailCase.read(ATTENDEES_AND_DURATION_HEARING_RESULT, String.class).orElseThrow());
    }

    @Test
    void should_mark_a_paper_hearing_and_keep_unknown_channels_as_they_are() {
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("ONPPRS", "OTHER"));

        handler.handle(MID_EVENT, callback);

        assertEquals("Yes", bailCase.read(ATTENDEES_AND_DURATION_PAPER_HEARING, String.class).orElseThrow());
        assertEquals(
            "On the Papers, OTHER",
            bailCase.read(ATTENDEES_AND_DURATION_HEARING_METHODS, String.class).orElseThrow()
        );
    }

    @Test
    void should_keep_the_hearing_day_already_chosen() {
        handler.handle(MID_EVENT, callback);
        DynamicList dates = bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow();
        bailCase.write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(dates.getListItems().get(1), dates.getListItems())
        );

        handler.handle(MID_EVENT, callback);

        assertEquals(
            DAY_TWO,
            bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class).orElseThrow().getValue().getCode()
        );
    }

    @Test
    void should_cope_with_a_hearing_that_has_no_planned_days_or_channels() {
        when(hearingDetails.getHearingChannels()).thenReturn(null);
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(new HearingActualsData());

        handler.handle(MID_EVENT, callback);

        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_HEARING_DATE, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY, String.class).orElseThrow());
        assertEquals("", bailCase.read(ATTENDEES_AND_DURATION_HEARING_METHODS, String.class).orElseThrow());
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class)
            .orElseThrow().getListItems().isEmpty());
    }

    @Test
    void should_do_nothing_when_no_hearing_is_selected() {
        bailCase.write(ATTENDEES_AND_DURATION_HEARING, selected(""));

        handler.handle(MID_EVENT, callback);

        verifyNoInteractions(hearingService, hearingActualsService);
        assertTrue(bailCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class).isEmpty());
    }

    @Test
    void should_only_handle_the_select_hearing_page_of_record_attendees_and_duration() {
        for (Event event : Event.values()) {
            when(callback.getEvent()).thenReturn(event);
            for (PreSubmitCallbackStage stage : PreSubmitCallbackStage.values()) {
                boolean expected = event == Event.RECORD_ATTENDEES_AND_DURATION && stage == MID_EVENT;
                assertEquals(expected, handler.canHandle(stage, callback));
            }
        }

        when(callback.getEvent()).thenReturn(Event.RECORD_ATTENDEES_AND_DURATION);
        when(callback.getPageId()).thenReturn("tribunalDecision");
        assertFalse(handler.canHandle(MID_EVENT, callback));
        assertThatThrownBy(() -> handler.handle(MID_EVENT, callback))
            .isExactlyInstanceOf(IllegalStateException.class)
            .hasMessage("Cannot handle callback");
    }

    @Test
    void should_not_allow_null_arguments() {
        assertThatThrownBy(() -> handler.canHandle(null, callback))
            .isExactlyInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> handler.canHandle(MID_EVENT, null))
            .isExactlyInstanceOf(NullPointerException.class);
    }

    private static DynamicList selected(String code) {
        return new DynamicList(new Value(code, code), List.of(new Value(HEARING_ID, "Bail")));
    }

    private static HearingActualsData completedActuals(HearingOutcome outcome, ActualHearingDay day) {
        HearingActualsData actuals = actuals(DAY_ONE, DAY_TWO);
        actuals.setHearingActuals(HearingActuals.builder()
            .hearingOutcome(outcome)
            .actualHearingDays(Set.of(day))
            .build());
        return actuals;
    }

    private static HearingActualsData actuals(String... plannedStartTimes) {
        List<PlannedHearingDay> days = List.of(plannedStartTimes).stream()
            .map(start -> PlannedHearingDay.builder().plannedStartTime(start).build())
            .toList();
        return HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingDays(days).build())
            .build();
    }
}
