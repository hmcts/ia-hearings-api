package uk.gov.hmcts.reform.iahearingsapi.domain.handlers.servicedatahandlers;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.ccd.client.model.StartEventResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCase;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingCentre;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceDataFieldDefinition;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.HoursMinutes;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.State;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.DispatchPriority;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.ListingStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.CoreCaseDataService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.LocationRefDataService;
import uk.gov.hmcts.reform.iahearingsapi.infrastructure.clients.model.refdata.CourtVenue;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.ARIA_LISTING_REFERENCE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.CURRENT_HEARING_ID;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.HEARINGS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.HEARING_CHANNEL;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.IS_CASE_USING_LOCATION_REF_DATA;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.IS_REMOTE_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.LISTING_LENGTH;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.LISTING_LOCATION;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.LIST_CASE_HEARING_CENTRE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.LIST_CASE_HEARING_DATE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCaseFieldDefinition.STF_24W_PREVIOUS_STATUS_WAS_YES_AUTO_GENERATED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceDataFieldDefinition.CASE_REF;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceDataFieldDefinition.DURATION;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.Event.EDIT_CASE_LISTING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.State.APPEAL_SUBMITTED;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.State.PREPARE_FOR_HEARING;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo.NO;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo.YES;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel.INTER;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel.ONPPRS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel.TEL;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel.VID;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingType.COSTS;
import static uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingType.SUBSTANTIVE;
import static uk.gov.hmcts.reform.iahearingsapi.domain.service.CoreCaseDataService.CASE_TYPE_ASYLUM;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import uk.gov.hmcts.reform.ccd.client.model.StartEventResponse;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.AsylumCase;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingCentre;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ServiceDataFieldDefinition;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.HoursMinutes;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.State;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.callback.DispatchPriority;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HmcStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.ListingStatus;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.CoreCaseDataService;
import uk.gov.hmcts.reform.iahearingsapi.domain.service.LocationRefDataService;
import uk.gov.hmcts.reform.iahearingsapi.infrastructure.clients.model.refdata.CourtVenue;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class SubstantiveHearingEditedHandlerTest {


    private static final String GLASGOW_EPIMMS_ID = "366559";
    private static final String LISTING_REFERENCE = "LAI";
    private static final String CASE_REFERENCE = "1111";
    private static final String HEARING_ID = "12345";
    private static final LocalDateTime NEXT_HEARING_DATE = LocalDateTime.of(2023, 9, 29, 12, 0);
    private static final String HEARING_VENUE_ID = GLASGOW_EPIMMS_ID;
    public static final String COURT_NAME = "Manchester Magistrates Court";
    @Mock
    CoreCaseDataService coreCaseDataService;
    @Mock
    StartEventResponse startEventResponse;
    @Mock
    ServiceData serviceData;
    @Mock
    AsylumCase asylumCase;
    @Mock
    LocationRefDataService locationRefDataService;
    @Mock
    CaseDetails caseDetails;

    private SubstantiveHearingEditedHandler substantiveHearingEditedHandler;

    private DynamicList hearingLocationList = new DynamicList(
        new Value("231596", "Hendon Magistrates Court"),
        List.of(new Value("231596", "Hendon Magistrates Court"))
    );

    @BeforeEach
    public void setUp() {

        substantiveHearingEditedHandler = new SubstantiveHearingEditedHandler(
            locationRefDataService, coreCaseDataService);
        when(serviceData.read(CASE_REF, String.class)).thenReturn(Optional.of(CASE_REFERENCE));
        when(serviceData.read(ServiceDataFieldDefinition.HMC_STATUS, HmcStatus.class))
            .thenReturn(Optional.of(HmcStatus.LISTED));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_LISTING_STATUS, ListingStatus.class))
            .thenReturn(Optional.of(ListingStatus.FIXED));
        when(coreCaseDataService.getCaseState(CASE_REFERENCE))
            .thenReturn(PREPARE_FOR_HEARING);
        when(coreCaseDataService.getCaseDetails(CASE_REFERENCE))
            .thenReturn(caseDetails);
        when(caseDetails.getState()).thenReturn(String.valueOf(PREPARE_FOR_HEARING));
        when(coreCaseDataService.mapCaseDetailsToAsylumCase(caseDetails)).thenReturn(asylumCase);
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(INTER)));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_TYPE, String.class))
            .thenReturn(Optional.of(SUBSTANTIVE.getKey()));

        List<CourtVenue> courtVenueList = List.of(new CourtVenue(
            "Manchester Magistrates",
            COURT_NAME,
            "231596",
            "Y",
            "Open",
            "Priory Courts, 33 Bull Street",
            "B4 6DS",
            "Court"
        ));


        when(locationRefDataService.getCourtVenuesAsServiceUser()).thenReturn(courtVenueList);
        when(locationRefDataService.getHearingLocationsDynamicList(true)).thenReturn(hearingLocationList);
    }

    @Test
    void should_have_early_dispatch_priority() {
        assertEquals(DispatchPriority.EARLY, substantiveHearingEditedHandler.getDispatchPriority());
    }

    @Test
    void should_handle_only_if_service_data_qualifies() {
        assertTrue(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_not_handle_if_hearing_type_unqualified() {
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_TYPE, String.class))
            .thenReturn(Optional.of(COSTS.getKey()));
        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_not_handle_if_hmc_status_unqualified() {
        when(serviceData.read(ServiceDataFieldDefinition.HMC_STATUS, HmcStatus.class))
            .thenReturn(Optional.of(HmcStatus.CLOSED));
        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_not_handle_if_hearing_channels_on_papers() {
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS, List.class))
            .thenReturn(Optional.of(List.of(HearingChannel.ONPPRS)));
        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_not_handle_if_hearing_listing_status_unqualified() {
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_LISTING_STATUS, ListingStatus.class))
            .thenReturn(Optional.of(ListingStatus.DRAFT));
        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_not_handle_if_24w_case_and_hearing_centre_not_set() {
        when(asylumCase.read(STF_24W_PREVIOUS_STATUS_WAS_YES_AUTO_GENERATED, YesOrNo.class))
            .thenReturn(Optional.of(YesOrNo.YES));
        when(asylumCase.read(LIST_CASE_HEARING_CENTRE, HearingCentre.class))
            .thenReturn(Optional.empty());

        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @ParameterizedTest
    @EnumSource(value = State.class, names = {
        "PREPARE_FOR_HEARING",
        "FINAL_BUNDLING",
        "PRE_HEARING",
        "DECISION",
        "RESPONDENT_REVIEW",
        "AWAITING_RESPONDENT_EVIDENCE",
        "CASE_BUILDING",
        "CASE_UNDER_REVIEW",
        "SUBMIT_HEARING_REQUIREMENTS",
        "AWAITING_REASONS_FOR_APPEAL",
        "REASONS_FOR_APPEAL_SUBMITTED",
        "CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED",
        "AWAITING_CLARIFYING_QUESTIONS_ANSWERS"
    }, mode = EnumSource.Mode.EXCLUDE)
    void should_not_handle_if_case_state_invalid(State state) {
        when(caseDetails.getState()).thenReturn(String.valueOf(state));

        assertFalse(substantiveHearingEditedHandler.canHandle(serviceData));
    }


    @ParameterizedTest
    @EnumSource(value = State.class, names = {
        "PREPARE_FOR_HEARING",
        "FINAL_BUNDLING",
        "PRE_HEARING",
        "DECISION",
        "RESPONDENT_REVIEW",
        "AWAITING_RESPONDENT_EVIDENCE",
        "CASE_BUILDING",
        "CASE_UNDER_REVIEW",
        "SUBMIT_HEARING_REQUIREMENTS",
        "AWAITING_REASONS_FOR_APPEAL",
        "REASONS_FOR_APPEAL_SUBMITTED",
        "CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED",
        "AWAITING_CLARIFYING_QUESTIONS_ANSWERS"
    })
    void should_handle_if_case_state_valid(State state) {
        when(caseDetails.getState()).thenReturn(String.valueOf(state));

        assertTrue(substantiveHearingEditedHandler.canHandle(serviceData));
    }

    @Test
    void should_throw_error_if_cannot_handle() {
        when(coreCaseDataService.getCaseState(CASE_REFERENCE))
            .thenReturn(APPEAL_SUBMITTED);

        assertThrows(IllegalStateException.class, () -> substantiveHearingEditedHandler.handle(serviceData));
    }

    @Test
    void should_trigger_events_when_hearing_date_changes() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.NEXT_HEARING_DATE, LocalDateTime.class))
            .thenReturn(Optional.of(NEXT_HEARING_DATE.plusDays(1)));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            LIST_CASE_HEARING_DATE,
            LocalDateTime.of(2023, 9, 30, 9, 45)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"))
        );
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_trigger_events_when_venue_changes() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_VENUE_ID, String.class))
            .thenReturn(Optional.of(HearingCentre.BRADFORD.getEpimsId()));
        String listCaseHearingDate = LocalDateTime.of(2023, 9, 29, 9, 45).toString();
        when(asylumCase.read(LIST_CASE_HEARING_DATE, String.class))
            .thenReturn(Optional.of(listCaseHearingDate));

        substantiveHearingEditedHandler.handle(serviceData);

        Map<String, Object> caseData = getCaseDataMapping();
        caseData.put(LIST_CASE_HEARING_CENTRE.value(), HearingCentre.BRADFORD);
        verify(asylumCase).write(
            LIST_CASE_HEARING_CENTRE, HearingCentre.BRADFORD
        );

        verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);

        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_trigger_events_when_duration_changes() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.DURATION, Integer.class))
            .thenReturn(Optional.of(100));
        String listCaseHearingDate = LocalDateTime.of(2023, 9, 29, 9, 45).toString();
        when(asylumCase.read(LIST_CASE_HEARING_DATE, String.class))
            .thenReturn(Optional.of(listCaseHearingDate));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(LISTING_LENGTH, new HoursMinutes(100));
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @ParameterizedTest
    @MethodSource("updateHearingCentreSource")
    void should_update_hearing_centre_when_channel_or_venue_updated(
        String currentChannel,
        List<HearingChannel> hearingChannel,
        String hearingLocation) {

        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(hearingChannel));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_VENUE_ID, String.class))
            .thenReturn(Optional.of(hearingLocation));
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(currentChannel)));

        substantiveHearingEditedHandler.handle(serviceData);

        String dateTimeAtTen = LocalDateTime.of(2023, 9, 29, 10, 0)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"));
        String dateTimeAtNineFortyFive = LocalDateTime.of(2023, 9, 29, 9, 45)
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"));

        if (hearingChannel.equals(List.of(INTER))
            && hearingLocation.equals(HearingCentre.BIRMINGHAM.getEpimsId())) {

            verify(asylumCase).write(LIST_CASE_HEARING_CENTRE, HearingCentre.BIRMINGHAM);
            verify(asylumCase).write(LIST_CASE_HEARING_DATE, dateTimeAtTen);
            verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);

        } else if (hearingChannel.equals(List.of(INTER))
            && hearingLocation.equals(HearingCentre.GLASGOW.getEpimsId())) {

            verify(asylumCase).write(LIST_CASE_HEARING_CENTRE, HearingCentre.GLASGOW_TRIBUNALS_CENTRE);
            verify(asylumCase).write(LIST_CASE_HEARING_DATE, dateTimeAtNineFortyFive);
            verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);

        } else if (hearingChannel.equals(List.of(TEL))
            && hearingLocation.equals(HearingCentre.GLASGOW.getEpimsId())) {

            verify(asylumCase).write(LIST_CASE_HEARING_CENTRE, HearingCentre.REMOTE_HEARING);
            verify(asylumCase).write(LIST_CASE_HEARING_DATE, dateTimeAtNineFortyFive);
            verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);

        } else if (hearingChannel.equals(List.of(TEL))
            && hearingLocation.equals(HearingCentre.BIRMINGHAM.getEpimsId())) {

            verify(asylumCase).write(LIST_CASE_HEARING_CENTRE, HearingCentre.REMOTE_HEARING);
            verify(asylumCase).write(LIST_CASE_HEARING_DATE, dateTimeAtTen);
            verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        } else if (hearingLocation.equals(HearingCentre.GLASGOW_TRIBUNALS_CENTRE.getEpimsId())) {

            verify(asylumCase).write(LIST_CASE_HEARING_CENTRE, HearingCentre.GLASGOW_TRIBUNALS_CENTRE);
            verify(asylumCase).write(LIST_CASE_HEARING_DATE, dateTimeAtNineFortyFive);
            verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        }
    }

    private static Stream<Arguments> updateHearingCentreSource() {
        return Stream.of(
            Arguments.of(INTER.name(), List.of(INTER), HearingCentre.BIRMINGHAM.getEpimsId(), true),
            Arguments.of(INTER.name(), List.of(ONPPRS), HearingCentre.GLASGOW.getEpimsId(), true),
            Arguments.of(INTER.name(), List.of(TEL), HearingCentre.GLASGOW.getEpimsId(), true),
            Arguments.of(INTER.name(), List.of(TEL), HearingCentre.BIRMINGHAM.getEpimsId(), true)
        );
    }


    @Test
    void should_trigger_events_when_hearing_channel_updated_from_inPerson_to_onThePapers() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(ONPPRS)));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            HEARING_CHANNEL, new DynamicList(
                new Value(
                    ONPPRS.name(),
                    ONPPRS.getLabel()
                ), List.of(new Value(
                ONPPRS.name(),
                ONPPRS.getLabel()
            ))
            )
        );

        verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_trigger_events_when_hearing_channel_updated_from_inPerson_remote() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(VID)));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            HEARING_CHANNEL, new DynamicList(
                new Value(
                    VID.name(),
                    VID.getLabel()
                ), List.of(new Value(
                VID.name(),
                VID.getLabel()
            ))
            )
        );
        verify(asylumCase).write(eq(LIST_CASE_HEARING_CENTRE), any(HearingCentre.class));
        verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);

    }

    @Test
    void should_trigger_events_when_hearing_channel_updated_from_remote_to_inPerson() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(INTER)));
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class))
            .thenReturn(Optional.of(new DynamicList(VID.name())));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            HEARING_CHANNEL, new DynamicList(
                new Value(
                    INTER.name(),
                    INTER.getLabel()
                ), List.of(new Value(
                INTER.name(),
                INTER.getLabel()
            ))
            )
        );
        verify(asylumCase).write(eq(LIST_CASE_HEARING_CENTRE), any(HearingCentre.class));
        verify(asylumCase).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_not_trigger_events_when_nothing_is_updated() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class)).thenReturn(Optional.of(
            new DynamicList(VID.name())));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(VID)));
        String listCaseHearingDate = LocalDateTime.of(2023, 9, 29, 9, 45).toString();
        when(asylumCase.read(LIST_CASE_HEARING_DATE, String.class))
            .thenReturn(Optional.of(listCaseHearingDate));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase, never()).write(eq(LIST_CASE_HEARING_CENTRE), any());
        verify(asylumCase, never()).write(eq(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK), anyBoolean());
        verify(coreCaseDataService, never()).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_trigger_only_editListCase_event_when_hearing_channel_is_changed_from_video_to_tel() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class)).thenReturn(Optional.of(
            new DynamicList(VID.name())));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(TEL)));
        String listCaseHearingDate = LocalDateTime.of(2023, 9, 29, 9, 45).toString();
        when(asylumCase.read(LIST_CASE_HEARING_DATE, String.class))
            .thenReturn(Optional.of(listCaseHearingDate));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            HEARING_CHANNEL, new DynamicList(
                new Value(
                    TEL.name(),
                    TEL.getLabel()
                ), List.of(new Value(
                TEL.name(),
                TEL.getLabel()
            ))
            )
        );

        verify(asylumCase, never()).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_trigger_only_editCaseListing_event_when_hearing_channel_is_changed_from_tel_video() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class)).thenReturn(Optional.of(
            new DynamicList(TEL.name())));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(VID)));
        String listCaseHearingDate = LocalDateTime.of(2023, 9, 29, 9, 45).toString();
        when(asylumCase.read(LIST_CASE_HEARING_DATE, String.class))
            .thenReturn(Optional.of(listCaseHearingDate));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(
            HEARING_CHANNEL, new DynamicList(
                new Value(
                    VID.name(),
                    VID.getLabel()
                ), List.of(new Value(
                VID.name(),
                VID.getLabel()
            ))
            )
        );

        verify(asylumCase, never()).write(SHOULD_TRIGGER_REVIEW_INTERPRETER_TASK, YES);
        verify(coreCaseDataService).triggerSubmitEvent(
            EDIT_CASE_LISTING, CASE_REFERENCE, startEventResponse, asylumCase);
    }

    @Test
    void should_write_current_hearing_id_and_add_hearing_details_when_no_hearings_exist() {
        initializeServiceData();
        initializeAsylumCaseData();

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(CURRENT_HEARING_ID, HEARING_ID);
        verify(asylumCase).write(HEARINGS, List.of(hearingDetails(HEARING_ID, NEXT_HEARING_DATE, 150)));
    }

    @Test
    void should_replace_hearing_details_with_same_hearing_id_and_keep_others() {
        initializeServiceData();
        initializeAsylumCaseData();
        when(serviceData.read(ServiceDataFieldDefinition.NEXT_HEARING_DATE, LocalDateTime.class))
            .thenReturn(Optional.of(NEXT_HEARING_DATE.plusDays(1)));
        when(serviceData.read(DURATION, Integer.class))
            .thenReturn(Optional.of(100));

        HearingDetails otherHearing = hearingDetails("67890", NEXT_HEARING_DATE.minusDays(10), 60);
        HearingDetails previousVersionOfHearing = hearingDetails(HEARING_ID, NEXT_HEARING_DATE, 150);
        when(asylumCase.read(HEARINGS))
            .thenReturn(Optional.of(new ArrayList<>(List.of(otherHearing, previousVersionOfHearing))));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(HEARINGS, List.of(
            otherHearing,
            hearingDetails(HEARING_ID, NEXT_HEARING_DATE.plusDays(1), 100)
        ));
    }

    @Test
    void should_add_hearing_details_when_hearing_id_not_in_existing_hearings() {
        initializeServiceData();
        initializeAsylumCaseData();

        HearingDetails otherHearing = hearingDetails("67890", NEXT_HEARING_DATE.minusDays(10), 60);
        when(asylumCase.read(HEARINGS))
            .thenReturn(Optional.of(new ArrayList<>(List.of(otherHearing))));

        substantiveHearingEditedHandler.handle(serviceData);

        verify(asylumCase).write(HEARINGS, List.of(
            otherHearing,
            hearingDetails(HEARING_ID, NEXT_HEARING_DATE, 150)
        ));
    }

    private static HearingDetails hearingDetails(String hearingId, LocalDateTime hearingDateTime, int duration) {
        return HearingDetails.builder()
            .hearingID(hearingId)
            .hearingDateTime(hearingDateTime)
            .duration(duration)
            .build();
    }

    @ParameterizedTest
    @MethodSource("assignRefDataFieldsSource")
    void should_assign_ref_data_fields(HearingChannel hearingChannel, YesOrNo isRefDataEnabled,
                                       YesOrNo expectedIsRemoteHearing) {
        initializeServiceData();
        initializeAsylumCaseData();

        when(asylumCase.read(IS_CASE_USING_LOCATION_REF_DATA, YesOrNo.class))
            .thenReturn(Optional.of(isRefDataEnabled));

        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(hearingChannel)));
        when(serviceData.read(ServiceDataFieldDefinition.DURATION, Integer.class))
            .thenReturn(Optional.of(100));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_VENUE_ID, String.class))
            .thenReturn(Optional.of("231596"));
        when(serviceData.read(ServiceDataFieldDefinition.NEXT_HEARING_DATE, LocalDateTime.class))
            .thenReturn(Optional.of(NEXT_HEARING_DATE.plusDays(1)));

        substantiveHearingEditedHandler.handle(serviceData);

        DynamicList expectedRefDataListingLocation = new DynamicList(
            new Value("231596", COURT_NAME),
            hearingLocationList.getListItems()
        );

        if (isRefDataEnabled.equals(YES)) {
            verify(asylumCase).write(IS_REMOTE_HEARING, expectedIsRemoteHearing);
            verify(asylumCase).write(LISTING_LOCATION, expectedRefDataListingLocation);
        } else {
            verify(asylumCase, never()).write(IS_REMOTE_HEARING, expectedIsRemoteHearing);
            verify(asylumCase, never()).write(LISTING_LOCATION, expectedRefDataListingLocation);
        }
    }

    private static Stream<Arguments> assignRefDataFieldsSource() {

        return Stream.of(
            Arguments.of(INTER, YES, NO),
            Arguments.of(TEL, YES, YES),
            Arguments.of(VID, YES, YES),
            Arguments.of(INTER, NO, NO)
        );
    }

    private void initializeServiceData() {
        when(coreCaseDataService.startCaseEvent(EDIT_CASE_LISTING, CASE_REFERENCE, CASE_TYPE_ASYLUM))
            .thenReturn(startEventResponse);
        when(serviceData.read(CASE_REF, String.class))
            .thenReturn(Optional.of(CASE_REFERENCE));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_ID, String.class))
            .thenReturn(Optional.of(HEARING_ID));
        when(coreCaseDataService.getCase(CASE_REFERENCE))
            .thenReturn(asylumCase);
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_CHANNELS))
            .thenReturn(Optional.of(List.of(INTER)));
        when(serviceData.read(ServiceDataFieldDefinition.NEXT_HEARING_DATE, LocalDateTime.class))
            .thenReturn(Optional.of(NEXT_HEARING_DATE));
        when(serviceData.read(ServiceDataFieldDefinition.HEARING_VENUE_ID, String.class))
            .thenReturn(Optional.of(HEARING_VENUE_ID));
        when(serviceData.read(DURATION, Integer.class))
            .thenReturn(Optional.of(150));
    }

    private void initializeAsylumCaseData() {
        when(asylumCase.read(
            LIST_CASE_HEARING_DATE,
            String.class
        )).thenReturn(Optional.of(NEXT_HEARING_DATE.toString()));
        when(asylumCase.read(
            LIST_CASE_HEARING_CENTRE,
            HearingCentre.class
        )).thenReturn(Optional.of(HearingCentre.GLASGOW));
        when(asylumCase.read(HEARING_CHANNEL, DynamicList.class)).thenReturn(Optional.of(
            new DynamicList(INTER.name())));
        when(asylumCase.read(LISTING_LENGTH, HoursMinutes.class)).thenReturn(Optional.of(new HoursMinutes(150)));
    }

    @NotNull
    private static Map<String, Object> getCaseDataMapping() {
        Map<String, Object> caseData = new HashMap<>();
        caseData.put(ARIA_LISTING_REFERENCE.value(), LISTING_REFERENCE);
        caseData.put(
            LIST_CASE_HEARING_DATE.value(),
            LocalDateTime.of(2023, 9, 29, 12, 0)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS"))
        );
        caseData.put(LISTING_LENGTH.value(), new HoursMinutes(150));
        caseData.put(LIST_CASE_HEARING_CENTRE.value(), HearingCentre.GLASGOW_TRIBUNALS_CENTRE);
        return caseData;
    }
}
