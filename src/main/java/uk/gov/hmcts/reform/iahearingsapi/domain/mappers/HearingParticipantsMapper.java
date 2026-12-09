package uk.gov.hmcts.reform.iahearingsapi.domain.mappers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.HearingParticipant;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.IdValue;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.HearingChannel;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.PartyType;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualDayParty;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualIndividualDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActuals;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActualsData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingPlanned;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.IndividualDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.OrganisationDetails;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.Party;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PartyOneOff;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PlannedHearingDay;

/**
 * Maps between HMC's hearing parties and the attendees recorded on the attendees and duration pages,
 * shared by the Asylum (recordAttendeesAndDuration) and Bail (recordTheDecision) events.
 */
public final class HearingParticipantsMapper {

    private HearingParticipantsMapper() {
    }

    public static List<IdValue<HearingParticipant>> toParticipants(
        HearingActualsData actuals,
        String selectedStartTime
    ) {
        Optional<PlannedHearingDay> plannedDay = selectedHearingDay(actuals, selectedStartTime);

        Optional<List<ActualDayParty>> recordedParties = plannedDay
            .flatMap(day -> findActualHearingDay(actuals, day.getPlannedStartTime()))
            .map(ActualHearingDay::getActualDayParties)
            .filter(parties -> !parties.isEmpty());
        if (recordedParties.isPresent()) {
            return fromActualDayParties(recordedParties.get(), plannedPartyIds(actuals));
        }

        List<Party> parties = plannedDay
            .map(PlannedHearingDay::getParties)
            .orElse(List.of());

        List<IdValue<HearingParticipant>> participants = new ArrayList<>();
        for (Party party : parties) {
            // only individuals attend; organisations (e.g. the Home Office, a legal rep's firm) are not listed
            if (isOrganisation(party)) {
                continue;
            }
            participants.add(new IdValue<>(String.valueOf(participants.size() + 1), toParticipant(party)));
        }
        return participants;
    }

    public static Optional<ActualHearingDay> findActualHearingDay(HearingActualsData actuals, String plannedStartTime) {
        String plannedDate = toDate(plannedStartTime);
        if (plannedDate == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(actuals)
            .map(HearingActualsData::getHearingActuals)
            .map(HearingActuals::getActualHearingDays)
            .orElse(Set.of())
            .stream()
            .filter(Objects::nonNull)
            .filter(day -> day.getHearingDate() != null && day.getHearingDate().startsWith(plannedDate))
            .findFirst();
    }

    public static List<ActualDayParty> toActualDayParties(List<HearingParticipant> participants) {
        List<String> partyIds = participants.stream()
            .map(participant -> Optional.ofNullable(blankToNull(participant.getPartyId()))
                .orElseGet(() -> UUID.randomUUID().toString()))
            .toList();

        Map<String, String> partyIdByRole = new HashMap<>();
        for (int i = 0; i < participants.size(); i++) {
            String role = toHmcPartyRole(code(participants.get(i).getRole()));
            if (role != null) {
                partyIdByRole.putIfAbsent(role, partyIds.get(i));
            }
        }

        List<ActualDayParty> parties = new ArrayList<>();
        for (int i = 0; i < participants.size(); i++) {
            parties.add(toActualDayParty(participants.get(i), partyIds.get(i), partyIdByRole));
        }
        return parties;
    }

    private static Optional<PlannedHearingDay> selectedHearingDay(
        HearingActualsData actuals,
        String selectedStartTime
    ) {
        List<PlannedHearingDay> days = Optional.ofNullable(actuals)
            .map(HearingActualsData::getHearingPlanned)
            .map(HearingPlanned::getPlannedHearingDays)
            .orElse(List.of());

        return days.stream()
            .filter(day -> Objects.equals(day.getPlannedStartTime(), selectedStartTime))
            .findFirst()
            .or(() -> days.stream().findFirst());
    }

    private static String toDate(String plannedStartTime) {
        if (plannedStartTime == null || plannedStartTime.length() < 10) {
            return null;
        }
        return plannedStartTime.substring(0, 10);
    }

    private static Set<String> plannedPartyIds(HearingActualsData actuals) {
        return Optional.ofNullable(actuals)
            .map(HearingActualsData::getHearingPlanned)
            .map(HearingPlanned::getPlannedHearingDays)
            .orElse(List.of())
            .stream()
            .flatMap(day -> Optional.ofNullable(day.getParties()).orElse(List.of()).stream())
            .map(Party::getPartyId)
            .filter(HearingParticipantsMapper::isNotBlank)
            .collect(Collectors.toSet());
    }

    private static List<IdValue<HearingParticipant>> fromActualDayParties(
        List<ActualDayParty> parties,
        Set<String> plannedPartyIds
    ) {
        Map<String, String> roleByPartyId = new HashMap<>();
        for (ActualDayParty party : parties) {
            String role = toRole(normalise(party.getPartyRole()));
            if (isNotBlank(party.getActualPartyId()) && role != null) {
                roleByPartyId.putIfAbsent(party.getActualPartyId(), role);
            }
        }

        List<IdValue<HearingParticipant>> participants = new ArrayList<>();
        for (ActualDayParty party : parties) {
            boolean planned = party.getActualPartyId() != null && plannedPartyIds.contains(party.getActualPartyId());
            participants.add(new IdValue<>(
                String.valueOf(participants.size() + 1),
                fromActualDayParty(party, planned, roleByPartyId)
            ));
        }
        return participants;
    }

    private static HearingParticipant fromActualDayParty(
        ActualDayParty party,
        boolean planned,
        Map<String, String> roleByPartyId
    ) {
        String partyRole = normalise(party.getPartyRole());
        String role = toRole(partyRole);
        String roleLabel = Optional.ofNullable(toRoleLabel(role)).orElse(partyRole);
        Optional<ActualIndividualDetails> individual = Optional.ofNullable(party.getIndividualDetails());
        String firstName = individual.map(ActualIndividualDetails::getFirstName).orElse(null);
        String lastName = individual.map(ActualIndividualDetails::getLastName).orElse(null);

        HearingParticipant.HearingParticipantBuilder participant = HearingParticipant.builder()
            .partyId(party.getActualPartyId())
            .firstName(firstName)
            .lastName(lastName)
            .role(role == null ? null : new DynamicList(new Value(role, roleLabel), List.of()))
            .attendanceType(toAttendanceType(party.getPartyChannelSubType()))
            .organisation(blankToNull(party.getActualOrganisationName()));

        if (planned) {
            return participant
                .firstNameLabel(firstName)
                .lastNameLabel(lastName)
                .roleLabel(roleLabel)
                .prefilled(YesOrNo.YES)
                .build();
        }

        String representedRole = Optional.ofNullable(blankToNull(party.getRepresentedParty()))
            .map(roleByPartyId::get)
            .orElse(null);
        return participant
            .representedParty(representedRole == null ? null : toRoleList(representedRole))
            .prefilled(YesOrNo.NO)
            .build();
    }

    private static DynamicList toRoleList(String role) {
        return new DynamicList(new Value(role, Optional.ofNullable(toRoleLabel(role)).orElse(role)), List.of());
    }

    private static boolean isOrganisation(Party party) {
        if (party.getPartyType() != null && !party.getPartyType().isBlank()) {
            return PartyType.ORG.getPartyType().equalsIgnoreCase(party.getPartyType().trim());
        }
        return Optional.ofNullable(party.getOneOf()).orElse(List.of()).stream()
            .anyMatch(o -> o.getOrganisationDetails() != null && o.getIndividualDetails() == null);
    }

    private static HearingParticipant toParticipant(Party party) {
        List<PartyOneOff> details = Optional.ofNullable(party.getOneOf()).orElse(List.of());
        Optional<IndividualDetails> individual = details.stream()
            .map(PartyOneOff::getIndividualDetails)
            .filter(Objects::nonNull)
            .findFirst();
        Optional<OrganisationDetails> organisation = details.stream()
            .map(PartyOneOff::getOrganisationDetails)
            .filter(Objects::nonNull)
            .findFirst();

        String partyRole = normalise(party.getPartyRole());
        String role = toRole(partyRole);
        String roleLabel = Optional.ofNullable(toRoleLabel(role)).orElse(partyRole);

        String firstName = individual.map(IndividualDetails::getFirstName).orElse(null);
        String lastName = individual.map(IndividualDetails::getLastName).orElse(null);

        return HearingParticipant.builder()
            .partyId(party.getPartyId())
            .firstName(firstName)
            .lastName(lastName)
            .firstNameLabel(firstName)
            .lastNameLabel(lastName)
            .role(role == null ? null : new DynamicList(new Value(role, roleLabel), List.of()))
            .roleLabel(roleLabel)
            .prefilled(YesOrNo.YES)
            .attendanceType(toAttendanceType(party.getPartyChannelSubType()))
            .organisation(organisation.map(OrganisationDetails::getName).orElse(null))
            .build();
    }

    private static String normalise(String partyRole) {
        return Optional.ofNullable(partyRole)
            .map(String::trim)
            .map(value -> value.toUpperCase(Locale.UK))
            .filter(value -> !value.isEmpty())
            .orElse(null);
    }

    private static String toRole(String partyRole) {
        if (partyRole == null) {
            return null;
        }
        return switch (partyRole) {
            case "APPL" -> "APEL";
            case "LR" -> "LGRP";
            default -> partyRole;
        };
    }

    private static String toRoleLabel(String role) {
        if (role == null) {
            return null;
        }
        return switch (role) {
            case "RESP" -> "Respondent";
            case "APEL" -> "Appellant";
            case "WITN" -> "Witness";
            case "LGRP" -> "Legal Representative";
            default -> null;
        };
    }

    private static DynamicList toAttendanceType(String partyChannelSubType) {
        return Optional.ofNullable(partyChannelSubType)
            .map(String::trim)
            .filter(code -> !code.isEmpty())
            .map(code -> new DynamicList(new Value(code, code), List.of()))
            .orElse(null);
    }

    private static ActualDayParty toActualDayParty(
        HearingParticipant participant,
        String partyId,
        Map<String, String> partyIdByRole
    ) {
        String channel = code(participant.getAttendanceType());
        boolean didNotAttend = HearingChannel.NA.name().equals(channel);
        boolean hasName = isNotBlank(participant.getFirstName()) || isNotBlank(participant.getLastName());

        return ActualDayParty.builder()
            .actualPartyId(partyId)
            .partyRole(toHmcPartyRole(code(participant.getRole())))
            .individualDetails(hasName
                ? new ActualIndividualDetails(participant.getFirstName(), participant.getLastName())
                : null)
            .actualOrganisationName(blankToNull(participant.getOrganisation()))
            .partyChannelSubType(channel)
            .didNotAttendFlag(didNotAttend)
            .representedParty(readRepresentedParty(participant, partyId, partyIdByRole))
            .build();
    }

    private static String code(DynamicList list) {
        return Optional.ofNullable(list)
            .map(DynamicList::getValue)
            .map(Value::getCode)
            .map(String::trim)
            .filter(code -> !code.isEmpty())
            .orElse(null);
    }

    private static String readRepresentedParty(
        HearingParticipant participant,
        String partyId,
        Map<String, String> partyIdByRole
    ) {
        if (participant.getPrefilled() == YesOrNo.YES) {
            return null;
        }
        return Optional.ofNullable(code(participant.getRepresentedParty()))
            .map(code -> partyIdByRole.get(toHmcPartyRole(code)))
            .filter(representedId -> !representedId.equals(partyId))
            .orElse(null);
    }

    private static String toHmcPartyRole(String role) {
        return "LR".equals(role) ? "LGRP" : role;
    }

    private static boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String blankToNull(String value) {
        return isNotBlank(value) ? value : null;
    }
}
