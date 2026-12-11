package uk.gov.hmcts.reform.iahearingsapi.domain.mappers;

import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.DynamicList;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.Value;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd.field.YesOrNo;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.ActualHearingDay;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActuals;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingActualsData;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingOutcome;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingPlanned;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.HearingResult;
import uk.gov.hmcts.reform.iahearingsapi.domain.entities.hmc.response.PauseDateTime;

@Slf4j
public final class RecordedHearingActuals {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final Optional<HearingOutcome> outcome;
    private final Optional<ActualHearingDay> recordedDay;
    private final Value dateOfHearing;
    private final String plannedHearingType;

    private RecordedHearingActuals(
        Optional<HearingOutcome> outcome,
        Optional<ActualHearingDay> recordedDay,
        Value dateOfHearing,
        String plannedHearingType
    ) {
        this.outcome = outcome;
        this.recordedDay = recordedDay;
        this.dateOfHearing = dateOfHearing;
        this.plannedHearingType = plannedHearingType;
    }

    public static RecordedHearingActuals from(HearingActualsData hearingActuals, List<Value> hearingDates) {
        Optional<HearingOutcome> outcome = Optional.ofNullable(hearingActuals.getHearingActuals())
            .map(HearingActuals::getHearingOutcome);
        Optional<Value> recordedDate = hearingDates.stream()
            .filter(date -> HearingParticipantsMapper.findActualHearingDay(hearingActuals, date.getCode()).isPresent())
            .findFirst();
        Optional<ActualHearingDay> recordedDay = recordedDate
            .flatMap(date -> HearingParticipantsMapper.findActualHearingDay(hearingActuals, date.getCode()));
        String plannedHearingType = Optional.ofNullable(hearingActuals.getHearingPlanned())
            .map(HearingPlanned::getPlannedHearingType)
            .map(String::trim)
            .orElse("");

        return new RecordedHearingActuals(
            outcome, recordedDay, recordedDate.orElse(new Value("", "")), plannedHearingType);
    }

    public boolean isRecorded() {
        return outcome.isPresent() || recordedDay.isPresent();
    }

    public boolean hasRecordedDay() {
        return recordedDay.isPresent();
    }

    public String stage() {
        return outcome.map(HearingOutcome::getHearingType)
            .map(String::trim)
            .filter(type -> !type.isEmpty())
            .orElse(plannedHearingType);
    }

    public String result() {
        return outcome.map(HearingOutcome::getHearingResult).map(String::trim).orElse("");
    }

    public DynamicList partHeardReason() {
        return HearingResult.ADJOURNED.getHmcValue().equals(result()) ? reasonList() : null;
    }

    public DynamicList cancellationReason() {
        return HearingResult.CANCELLED.getHmcValue().equals(result()) ? reasonList() : null;
    }

    public Value dateOfHearing() {
        return dateOfHearing;
    }

    public String startTime() {
        return recordedDay.map(ActualHearingDay::getHearingStartTime).map(RecordedHearingActuals::toTime)
            .orElse("");
    }

    public String finishTime() {
        return recordedDay.map(ActualHearingDay::getHearingEndTime).map(RecordedHearingActuals::toTime)
            .orElse("");
    }

    public YesOrNo hearingDayRequired() {
        return recordedDay.map(day -> day.isNotRequired() ? YesOrNo.NO : YesOrNo.YES).orElse(null);
    }

    public YesOrNo pausedTimeRequired() {
        return recordedDay.map(day -> pause().isPresent() ? YesOrNo.YES : YesOrNo.NO).orElse(null);
    }

    public String pauseStart() {
        return pause().map(PauseDateTime::getPauseStartTime).map(RecordedHearingActuals::toTime).orElse("");
    }

    public String pauseEnd() {
        return pause().map(PauseDateTime::getPauseEndTime).map(RecordedHearingActuals::toTime).orElse("");
    }

    private Optional<PauseDateTime> pause() {
        return recordedDay.map(ActualHearingDay::getPauseDateTimes)
            .flatMap(pauses -> pauses.stream().filter(Objects::nonNull).findFirst());
    }

    private DynamicList reasonList() {
        String reason = outcome.map(HearingOutcome::getHearingResultReasonType).map(String::trim).orElse("");
        return reason.isEmpty() ? null : new DynamicList(new Value(reason, reason), List.of());
    }

    private static String toTime(String dateTime) {
        if (dateTime == null || dateTime.isBlank()) {
            return "";
        }
        try {
            return LocalTime.from(DateTimeFormatter.ISO_DATE_TIME.parse(dateTime.trim())).format(TIME_FORMATTER);
        } catch (DateTimeException e) {
            log.warn("Could not read time from '{}'", dateTime);
            return "";
        }
    }
}
