package uk.gov.hmcts.reform.iahearingsapi.domain.handlers.presubmit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_DATE_OF_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DATE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_FINISH_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_CASE_REFERENCE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_ID;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_JUDGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_METHODS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_RESULT;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_STAGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_START_TIME;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAPER_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PARTICIPANTS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_END;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDEES_AND_DURATION_PAUSE_START;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ATTENDING_JUDGE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event.END_APPEAL;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event.RECORD_ATTENDEES_AND_DURATION;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage.MID_EVENT;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.Callback;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.PreSubmitCallbackStage;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingGetResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualDayParty;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualIndividualDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActuals;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActualsData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingOutcome;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PauseDateTime;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingPlanned;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PlannedHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingParticipant;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.IdValue;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.IndividualDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.OrganisationDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.Party;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PartyOneOff;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingActualsService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.HearingService;
import uk.gov.hmcts.reform.iahearingsapi.infrastructure.clients.model.hmc.HearingDetails;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RecordAttendeesAndDurationMidEventHandlerTest {

    private static final String SELECT_HEARING_PAGE_ID = "selectHearingRecordAttendeesAndDuration";
    private static final String OTHER_PAGE_ID = "recordAttendeesAndDuration";
    private static final String TIMES_PAGE_ID = "timesRecordAttendeesAndDuration";
    private static final String HEARING_ID = "2000000001";
    private static final long CASE_ID = 1792753454172580L;
    private static final String PLANNED_START_TIME = "2023-01-20T10:00:00";
    private static final String SECOND_PLANNED_START_TIME = "2023-01-21T10:00:00";

    private static final List<AsylumCaseFieldDefinition> HEARING_FIELDS = List.of(
        ATTENDEES_AND_DURATION_CASE_REFERENCE,
        ATTENDEES_AND_DURATION_HEARING_ID,
        ATTENDEES_AND_DURATION_HEARING_DATE,
        ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY,
        ATTENDEES_AND_DURATION_PAPER_HEARING,
        ATTENDEES_AND_DURATION_HEARING_METHODS,
        ATTENDEES_AND_DURATION_HEARING_STAGE,
        ATTENDEES_AND_DURATION_HEARING_RESULT,
        ATTENDEES_AND_DURATION_HEARING_JUDGE,
        ATTENDEES_AND_DURATION_DATE_OF_HEARING,
        ATTENDEES_AND_DURATION_START_TIME,
        ATTENDEES_AND_DURATION_FINISH_TIME
    );

    private static final List<AsylumCaseFieldDefinition> BLANKED_FIELDS = List.of(
        ATTENDEES_AND_DURATION_HEARING_STAGE,
        ATTENDEES_AND_DURATION_HEARING_RESULT,
        ATTENDEES_AND_DURATION_HEARING_JUDGE,
        ATTENDEES_AND_DURATION_START_TIME,
        ATTENDEES_AND_DURATION_FINISH_TIME
    );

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
    private HearingGetResponse hearingGetResponse;
    @Mock
    private HearingDetails hearingDetails;

    private RecordAttendeesAndDurationMidEventHandler handler;

    @BeforeEach
    void setUp() {
        Value selectedHearing = new Value(HEARING_ID, "Substantive (Listed) - 20 January 2023");
        when(callback.getCaseDetails()).thenReturn(caseDetails);
        when(caseDetails.getCaseData()).thenReturn(asylumCase);
        when(caseDetails.getId()).thenReturn(CASE_ID);
        when(callback.getEvent()).thenReturn(RECORD_ATTENDEES_AND_DURATION);
        when(callback.getPageId()).thenReturn(SELECT_HEARING_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(selectedHearing, List.of(selectedHearing))));
        when(hearingService.getHearing(HEARING_ID)).thenReturn(hearingGetResponse);
        when(hearingGetResponse.getHearingDetails()).thenReturn(hearingDetails);
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("INTER", "VID"));
        PlannedHearingDay plannedHearingDay = PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME).build();
        when(hearingActualsService.getHearingActuals(HEARING_ID))
            .thenReturn(hearingActuals(List.of(plannedHearingDay)));

        handler = new RecordAttendeesAndDurationMidEventHandler(hearingService, hearingActualsService);
    }

    @Test
    void should_fetch_selected_hearing_and_write_its_details() {
        PreSubmitCallbackResponse<AsylumCase> response = handler.handle(MID_EVENT, callback);

        assertEquals(asylumCase, response.getData());
        verify(hearingService).getHearing(HEARING_ID);
        verify(hearingActualsService).getHearingActuals(HEARING_ID);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_CASE_REFERENCE, "1792753454172580");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_ID, HEARING_ID);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE, PLANNED_START_TIME);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY, "20 January 2023, 10:00");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAPER_HEARING, YesOrNo.NO.toString());
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_METHODS, "In Person, Video");
        BLANKED_FIELDS.forEach(field -> verify(asylumCase).write(field, ""));
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(new Value("", ""), List.of(new Value(PLANNED_START_TIME, "20 January 2023")))
        );
    }

    @Test
    void should_write_all_planned_hearing_days_as_dates_of_hearing() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME).build(),
            PlannedHearingDay.builder().plannedStartTime(SECOND_PLANNED_START_TIME).build()
        )));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE, PLANNED_START_TIME);
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(new Value("", ""), List.of(
                new Value(PLANNED_START_TIME, "20 January 2023"),
                new Value(SECOND_PLANNED_START_TIME, "21 January 2023")
            ))
        );
    }

    @Test
    void should_label_dates_of_hearing_in_uk_time() {
        String lateEveningUtcInSummer = "2023-06-20T23:30:00";
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(lateEveningUtcInSummer).build()
        )));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(new Value("", ""), List.of(new Value(lateEveningUtcInSummer, "21 June 2023")))
        );
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY, "21 June 2023, 00:30");
    }

    @Test
    void should_write_hearing_methods_as_comma_separated_labels() {
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("TEL", "NA", "ONPPRS"));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_METHODS, "Telephone, Not in Attendance, On the Papers");
    }

    @Test
    void should_fail_for_unknown_hearing_method() {
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("INTER", "UNKNOWN"));

        assertThatThrownBy(() -> handler.handle(MID_EVENT, callback))
            .isExactlyInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_write_paper_hearing_true_when_hearing_is_on_the_papers() {
        when(hearingDetails.getHearingChannels()).thenReturn(List.of("ONPPRS"));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAPER_HEARING, YesOrNo.YES.toString());
    }

    @Test
    void should_write_empty_hearing_date_and_dates_of_hearing_when_no_planned_hearing_days() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of()));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DATE_DISPLAY, "");
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(new Value("", ""), List.of())
        );
    }

    @Test
    void should_not_write_hearing_details_when_no_hearing_selected() {
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING, DynamicList.class)).thenReturn(Optional.empty());

        handler.handle(MID_EVENT, callback);

        verifyNoInteractions(hearingService);
        verifyNoInteractions(hearingActualsService);
        HEARING_FIELDS.forEach(field -> verify(asylumCase, never()).write(eq(field), any()));
    }

    @Test
    void should_not_run_when_not_on_select_hearing_page() {
        when(callback.getPageId()).thenReturn(OTHER_PAGE_ID);

        handler.handle(MID_EVENT, callback);

        verifyNoInteractions(hearingService);
        verifyNoInteractions(hearingActualsService);
        HEARING_FIELDS.forEach(field -> verify(asylumCase, never()).write(eq(field), any()));
    }

    @Test
    void should_populate_participants_from_selected_hearing_day_on_times_page() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        Value selectedDay = new Value(SECOND_PLANNED_START_TIME, "21 January 2023");
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(selectedDay, List.of(selectedDay))));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME)
                .parties(List.of(individual("p0", "WITN", "TEL", "Not", "Selected"))).build(),
            PlannedHearingDay.builder().plannedStartTime(SECOND_PLANNED_START_TIME).parties(List.of(
                individual("p1", " apel ", "VIDTEAMS", "John", "Smith"),
                individual("p2", "LGRP", "INTER", "Jane", "Doe"),
                individual("p3", "INTP", "TELCVP", "Ivan", "Petrov"),
                Party.builder().partyId("p4").partyRole("RESP").partyChannelSubType("NA")
                    .oneOf(List.of(PartyOneOff.builder()
                        .organisationDetails(OrganisationDetails.builder().name("Home Office").build())
                        .build()))
                    .build()
            )).build()
        )));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("p1", "John", "Smith", "APEL", "Appellant", "VIDTEAMS", null)),
            new IdValue<>("2", prefilled("p2", "Jane", "Doe", "LGRP", "Legal Representative", "INTER", null)),
            new IdValue<>("3", prefilled("p3", "Ivan", "Petrov", "INTP", "INTP", "TELCVP", null))
        ));
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, HEARING_ID + "|" + SECOND_PLANNED_START_TIME);
        verifyNoInteractions(hearingService);
        HEARING_FIELDS.forEach(field -> verify(asylumCase, never()).write(eq(field), any()));
    }

    @Test
    void should_keep_participants_when_already_populated_for_same_hearing_day() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        Value selectedDay = new Value(PLANNED_START_TIME, "20 January 2023");
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(selectedDay, List.of(selectedDay))));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, String.class))
            .thenReturn(Optional.of(HEARING_ID + "|" + PLANNED_START_TIME));

        handler.handle(MID_EVENT, callback);

        verifyNoInteractions(hearingActualsService);
        verify(asylumCase, never()).write(eq(ATTENDEES_AND_DURATION_PARTICIPANTS), any());
        verify(asylumCase, never()).write(eq(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE), any());
    }

    @Test
    void should_repopulate_participants_when_selected_hearing_day_changed() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        Value selectedDay = new Value(SECOND_PLANNED_START_TIME, "21 January 2023");
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(selectedDay, List.of(selectedDay))));
        when(asylumCase.read(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, String.class))
            .thenReturn(Optional.of(HEARING_ID + "|" + PLANNED_START_TIME));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(SECOND_PLANNED_START_TIME)
                .parties(List.of(individual("p1", "RESP", "INTER", "Ann", "Lee"))).build()
        )));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("p1", "Ann", "Lee", "RESP", "Respondent", "INTER", null))
        ));
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, HEARING_ID + "|" + SECOND_PLANNED_START_TIME);
    }

    @Test
    void should_reset_participants_source_on_select_hearing_page() {
        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, "");
    }

    @Test
    void should_populate_participants_from_first_hearing_day_when_no_day_selected() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class)).thenReturn(Optional.empty());
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME)
                .parties(List.of(individual("p1", "RESP", "ONPPRS", "Ann", "Lee"))).build()
        )));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("p1", "Ann", "Lee", "RESP", "Respondent", "ONPPRS", null))
        ));
    }

    @Test
    void should_write_empty_participants_when_no_planned_hearing_days() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of()));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of());
    }

    @Test
    void should_not_populate_participants_when_no_hearing_id() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.empty());

        handler.handle(MID_EVENT, callback);

        verifyNoInteractions(hearingActualsService);
        verify(asylumCase, never()).write(eq(ATTENDEES_AND_DURATION_PARTICIPANTS), any());
    }

    @Test
    void should_take_names_only_from_hmc_individual_details() {
        givenTimesPageForFirstHearingDay(List.of(
            individual("appellant-id", "APEL", "INTER", "Hmc", "Smith"),
            Party.builder().partyId("witness-id").partyRole("WITN").partyType("IND").partyChannelSubType("UNKNOWN")
                .build()
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("appellant-id", "Hmc", "Smith", "APEL", "Appellant", "INTER", null)),
            new IdValue<>("2", prefilled("witness-id", null, null, "WITN", "Witness", "UNKNOWN", null))
        ));
    }

    @Test
    void should_list_only_individual_parties() {
        givenTimesPageForFirstHearingDay(List.of(
            individual("appellant-id", "APEL", "INTER", "John", "Smith").toBuilder().partyType("IND").build(),
            Party.builder().partyId("lr-org-id").partyRole("LGRP").partyType("ORG").partyChannelSubType("INTER")
                .build(),
            Party.builder().partyId("ho-id").partyRole("RESP").partyType(" org ").build(),
            Party.builder().partyId("untyped-org-id").partyRole("RESP")
                .oneOf(List.of(PartyOneOff.builder()
                    .organisationDetails(OrganisationDetails.builder().name("Home Office").build())
                    .build()))
                .build(),
            individual("witness-id", "WITN", "VIDTEAMS", "Jenny", "Bat")
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("appellant-id", "John", "Smith", "APEL", "Appellant", "INTER", null)),
            new IdValue<>("2", prefilled("witness-id", "Jenny", "Bat", "WITN", "Witness", "VIDTEAMS", null))
        ));
    }

    @Test
    void should_prefill_recorded_actuals_of_completed_hearing_for_editing() {
        when(asylumCase.read(ATTENDING_JUDGE, String.class)).thenReturn(Optional.of("Judge Rinder"));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedHearingActuals(
            HearingOutcome.builder().hearingType("BFA1-SUB").hearingResult("ADJOURNED")
                .hearingResultReasonType("judge-unwell").build(),
            ActualHearingDay.builder()
                .hearingDate("2023-01-21")
                .hearingStartTime("2023-01-21T09:45:00")
                .hearingEndTime("2023-01-21T12:15:00")
                .pauseDateTimes(List.of(new PauseDateTime("2023-01-21T10:30:00", "2023-01-21T10:45:00")))
                .build()
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-SUB");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_RESULT, "ADJOURNED");
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON,
            new DynamicList(new Value("judge-unwell", "judge-unwell"), List.of())
        );
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, null);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_JUDGE, "Judge Rinder");
        Value recordedDay = new Value(SECOND_PLANNED_START_TIME, "21 January 2023");
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(recordedDay, List.of(new Value(PLANNED_START_TIME, "20 January 2023"), recordedDay))
        );
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.YES);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_START_TIME, "09:45");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_FINISH_TIME, "12:15");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.YES);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSE_START, "10:30");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSE_END, "10:45");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, "");
    }

    @Test
    void should_prefill_cancelled_hearing_day_that_was_not_required() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedHearingActuals(
            HearingOutcome.builder().hearingType("BFA1-CMR").hearingResult("CANCELLED")
                .hearingResultReasonType("withdrawn").build(),
            ActualHearingDay.builder().hearingDate("2023-01-20").notRequired(true).build()
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-CMR");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_RESULT, "CANCELLED");
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON,
            new DynamicList(new Value("withdrawn", "withdrawn"), List.of())
        );
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, null);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_JUDGE, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED, YesOrNo.NO);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_START_TIME, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_FINISH_TIME, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED, YesOrNo.NO);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSE_START, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_PAUSE_END, "");
    }

    @Test
    void should_read_recorded_times_with_time_zone_and_skip_unreadable_ones() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedHearingActuals(
            HearingOutcome.builder().hearingResult("COMPLETED").build(),
            ActualHearingDay.builder()
                .hearingDate("2023-01-21T00:00:00")
                .hearingStartTime("2023-01-21T09:05:00.000Z")
                .hearingEndTime("not a time")
                .build()
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_RESULT, "COMPLETED");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON, null);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON, null);
        verify(asylumCase).write(ATTENDEES_AND_DURATION_START_TIME, "09:05");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_FINISH_TIME, "");
    }

    @Test
    void should_prefill_outcome_when_no_recorded_day_matches_planned_days() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(completedHearingActuals(
            HearingOutcome.builder().hearingType("BFA1-SUB").hearingResult("COMPLETED").build(),
            ActualHearingDay.builder().hearingDate("2023-02-01").hearingStartTime("2023-02-01T09:00:00").build()
        ));

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-SUB");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_START_TIME, "");
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_DATE_OF_HEARING,
            new DynamicList(new Value("", ""), List.of(
                new Value(PLANNED_START_TIME, "20 January 2023"),
                new Value(SECOND_PLANNED_START_TIME, "21 January 2023")
            ))
        );
        verify(asylumCase, never()).write(eq(ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED), any());
        verify(asylumCase, never()).write(eq(ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED), any());
    }

    @Test
    void should_not_prefill_recorded_fields_when_hearing_has_no_actuals() {
        when(asylumCase.read(ATTENDING_JUDGE, String.class)).thenReturn(Optional.of("Judge Rinder"));

        handler.handle(MID_EVENT, callback);

        BLANKED_FIELDS.forEach(field -> verify(asylumCase).write(field, ""));
        List.of(
            ATTENDEES_AND_DURATION_HEARING_PART_HEARD_REASON,
            ATTENDEES_AND_DURATION_HEARING_CANCELLATION_REASON,
            ATTENDEES_AND_DURATION_HEARING_DAY_REQUIRED,
            ATTENDEES_AND_DURATION_PAUSED_TIME_REQUIRED,
            ATTENDEES_AND_DURATION_PAUSE_START,
            ATTENDEES_AND_DURATION_PAUSE_END
        ).forEach(field -> verify(asylumCase, never()).write(eq(field), any()));
    }

    @Test
    void should_prefill_hearing_stage_with_planned_hearing_type_when_no_outcome_recorded() {
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder()
                .plannedHearingType("BFA1-SUB")
                .plannedHearingDays(List.of(
                    PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME).build()))
                .build())
            .build());

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_STAGE, "BFA1-SUB");
        verify(asylumCase).write(ATTENDEES_AND_DURATION_HEARING_RESULT, "");
    }

    @Test
    void should_populate_recorded_attendees_of_completed_hearing_on_times_page() {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        Value selectedDay = new Value(SECOND_PLANNED_START_TIME, "21 January 2023");
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(selectedDay, List.of(selectedDay))));
        HearingActualsData actuals = completedHearingActuals(
            HearingOutcome.builder().hearingResult("COMPLETED").build(),
            ActualHearingDay.builder().hearingDate("2023-01-21").actualDayParties(List.of(
                ActualDayParty.builder().actualPartyId("appellant-id").partyRole("APEL")
                    .individualDetails(new ActualIndividualDetails("José", "González"))
                    .partyChannelSubType("VIDTEAMS").didNotAttendFlag(false).build(),
                ActualDayParty.builder().actualPartyId("interpreter-id").partyRole("INTP")
                    .individualDetails(new ActualIndividualDetails("Ivan", "Petrov"))
                    .actualOrganisationName("Language Line")
                    .partyChannelSubType("TELCVP").representedParty("appellant-id").build(),
                ActualDayParty.builder().actualPartyId("witness-id").partyRole("WITN")
                    .individualDetails(new ActualIndividualDetails("Jenny", "Bat"))
                    .partyChannelSubType("NA").didNotAttendFlag(true).representedParty("unknown-id").build()
            )).build()
        );
        actuals.getHearingPlanned().getPlannedHearingDays().get(1)
            .setParties(List.of(individual("appellant-id", "APEL", "INTER", "José", "González")));
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(actuals);

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("appellant-id", "José", "González", "APEL", "Appellant", "VIDTEAMS", null)),
            new IdValue<>("2", HearingParticipant.builder()
                .partyId("interpreter-id")
                .firstName("Ivan")
                .lastName("Petrov")
                .role(new DynamicList(new Value("INTP", "INTP"), List.of()))
                .representedParty(new DynamicList(new Value("APEL", "Appellant"), List.of()))
                .attendanceType(attendance("TELCVP"))
                .organisation("Language Line")
                .prefilled(YesOrNo.NO)
                .build()),
            new IdValue<>("3", HearingParticipant.builder()
                .partyId("witness-id")
                .firstName("Jenny")
                .lastName("Bat")
                .role(new DynamicList(new Value("WITN", "Witness"), List.of()))
                .attendanceType(attendance("NA"))
                .prefilled(YesOrNo.NO)
                .build())
        ));
        verify(asylumCase).write(
            ATTENDEES_AND_DURATION_PARTICIPANTS_SOURCE, HEARING_ID + "|" + SECOND_PLANNED_START_TIME);
    }

    @Test
    void should_populate_planned_parties_when_no_attendees_recorded_for_selected_day() {
        givenTimesPageForFirstHearingDay(List.of(individual("p1", "RESP", "INTER", "Ann", "Lee")));
        HearingActualsData actuals = hearingActualsService.getHearingActuals(HEARING_ID);
        actuals.setHearingActuals(HearingActuals.builder().actualHearingDays(Set.of(
            ActualHearingDay.builder().hearingDate("2023-01-20").actualDayParties(List.of()).build(),
            ActualHearingDay.builder().hearingDate("2023-01-21").actualDayParties(List.of(
                ActualDayParty.builder().actualPartyId("other-day").partyRole("WITN").build()
            )).build()
        )).build());

        handler.handle(MID_EVENT, callback);

        verify(asylumCase).write(ATTENDEES_AND_DURATION_PARTICIPANTS, List.of(
            new IdValue<>("1", prefilled("p1", "Ann", "Lee", "RESP", "Respondent", "INTER", null))
        ));
    }

    @Test
    void should_fail_to_handle_if_invalid_event() {
        when(callback.getEvent()).thenReturn(END_APPEAL);

        assertThatThrownBy(() -> handler.handle(MID_EVENT, callback))
            .hasMessage("Cannot handle callback")
            .isExactlyInstanceOf(IllegalStateException.class);
    }

    @Test
    void it_can_only_handle_callback_for_target_event_and_stage() {
        for (Event event : Event.values()) {
            when(callback.getEvent()).thenReturn(event);

            for (PreSubmitCallbackStage callbackStage : PreSubmitCallbackStage.values()) {
                boolean canHandle = handler.canHandle(callbackStage, callback);

                if (callbackStage == MID_EVENT && event == RECORD_ATTENDEES_AND_DURATION) {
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

        assertThatThrownBy(() -> handler.canHandle(MID_EVENT, null))
            .hasMessage("callback must not be null")
            .isExactlyInstanceOf(NullPointerException.class);
    }

    private void givenTimesPageForFirstHearingDay(List<Party> parties) {
        when(callback.getPageId()).thenReturn(TIMES_PAGE_ID);
        when(asylumCase.read(ATTENDEES_AND_DURATION_HEARING_ID, String.class)).thenReturn(Optional.of(HEARING_ID));
        when(asylumCase.read(ATTENDEES_AND_DURATION_DATE_OF_HEARING, DynamicList.class)).thenReturn(Optional.empty());
        when(hearingActualsService.getHearingActuals(HEARING_ID)).thenReturn(hearingActuals(List.of(
            PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME).parties(parties).build()
        )));
    }

    private static Party individual(String partyId, String role, String channel, String firstName, String lastName) {
        return Party.builder()
            .partyId(partyId)
            .partyRole(role)
            .partyChannelSubType(channel)
            .oneOf(List.of(PartyOneOff.builder()
                .individualDetails(IndividualDetails.builder().firstName(firstName).lastName(lastName).build())
                .build()))
            .build();
    }

    private static HearingParticipant prefilled(String partyId, String firstName, String lastName, String role,
                                                String roleLabel, String attendanceType, String organisation) {
        return HearingParticipant.builder()
            .partyId(partyId)
            .firstName(firstName)
            .lastName(lastName)
            .firstNameLabel(firstName)
            .lastNameLabel(lastName)
            .role(role == null ? null : new DynamicList(new Value(role, roleLabel), List.of()))
            .roleLabel(roleLabel)
            .attendanceType(attendance(attendanceType))
            .organisation(organisation)
            .prefilled(YesOrNo.YES)
            .build();
    }

    private static HearingActualsData hearingActuals(List<PlannedHearingDay> plannedHearingDays) {
        return HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingDays(plannedHearingDays).build())
            .build();
    }

    private static HearingActualsData completedHearingActuals(HearingOutcome outcome, ActualHearingDay day) {
        return HearingActualsData.builder()
            .hearingPlanned(HearingPlanned.builder().plannedHearingDays(List.of(
                PlannedHearingDay.builder().plannedStartTime(PLANNED_START_TIME).build(),
                PlannedHearingDay.builder().plannedStartTime(SECOND_PLANNED_START_TIME).build()
            )).build())
            .hearingActuals(HearingActuals.builder()
                .hearingOutcome(outcome)
                .actualHearingDays(Set.of(day))
                .build())
            .build();
    }

    private static DynamicList attendance(String code) {
        return code == null ? null : new DynamicList(new Value(code, code), List.of());
    }
}
