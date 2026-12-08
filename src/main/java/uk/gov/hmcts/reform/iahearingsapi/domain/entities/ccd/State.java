package uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public enum State {

    APPEAL_STARTED("appealStarted"),
    APPEAL_SUBMITTED("appealSubmitted"),
    APPEAL_SUBMITTED_OUT_OF_TIME("appealSubmittedOutOfTime"),
    PENDING_PAYMENT("pendingPayment"),
    AWAITING_RESPONDENT_EVIDENCE("awaitingRespondentEvidence"),
    CASE_BUILDING("caseBuilding"),
    CASE_UNDER_REVIEW("caseUnderReview"),
    RESPONDENT_REVIEW("respondentReview"),
    SUBMIT_HEARING_REQUIREMENTS("submitHearingRequirements"),
    LISTING("listing"),
    PREPARE_FOR_HEARING("prepareForHearing"),
    FINAL_BUNDLING("finalBundling"),
    PRE_HEARING("preHearing"),
    HEARING_AND_OUTCOME("hearingAndOutcome"),
    DECIDED("decided"),
    AWAITING_REASONS_FOR_APPEAL("awaitingReasonsForAppeal"),
    REASONS_FOR_APPEAL_SUBMITTED("reasonsForAppealSubmitted"),
    FTPA_SUBMITTED("ftpaSubmitted"),
    FTPA_DECIDED("ftpaDecided"),
    AWAITING_CLARIFYING_QUESTIONS_ANSWERS("awaitingClarifyingQuestionsAnswers"),
    CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED("clarifyingQuestionsAnswersSubmitted"),
    AWAITING_CMA_REQUIREMENTS("awaitingCmaRequirements"),
    CMA_REQUIREMENTS_SUBMITTED("cmaRequirementsSubmitted"),
    CMA_ADJUSTMENTS_AGREED("cmaAdjustmentsAgreed"),
    CMA_LISTED("cmaListed"),
    ADJOURNED("adjourned"),
    DECISION("decision"),
    ENDED("ended"),
    APPEAL_TAKEN_OFFLINE("appealTakenOffline"),

    APPLICATION_STARTED("applicationStarted"),
    APPLICATION_STARTED_BY_LR("applicationStartedByLR"),
    APPLICATION_STARTED_BY_HO("applicationStartedByHO"),
    APPLICATION_ENDED("applicationEnded"),
    APPLICATION_SUBMITTED("applicationSubmitted"),
    BAIL_SUMMARY_UPLOADED("bailSummaryUploaded"),
    UNSIGNED_DECISION("unsignedDecision"),
    DECISION_DECIDED("decisionDecided"),
    DECISION_CONDITIONAL_BAIL("decisionConditionalBail"),
    @JsonEnumDefaultValue
    UNKNOWN("unknown");

    @JsonValue
    private final String id;

    @JsonCreator
    State(String id) {
        this.id = id;
    }

    @Override
    public String toString() {
        return id;
    }

    private static final Map<String, State> lookup = new HashMap<>();

    static {
        for (State state : State.values()) {
            lookup.put(state.id, state);
        }
    }

    public static State get(String name) {
        return lookup.get(name);
    }

    public boolean isValidListingState(boolean is24w, boolean hearingCentreEmpty) {
        if (is24w && hearingCentreEmpty) {
            return Set.of(
                AWAITING_RESPONDENT_EVIDENCE,
                CASE_BUILDING,
                CASE_UNDER_REVIEW,
                RESPONDENT_REVIEW,
                SUBMIT_HEARING_REQUIREMENTS,
                LISTING,
                PREPARE_FOR_HEARING,
                FINAL_BUNDLING,
                PRE_HEARING,
                AWAITING_REASONS_FOR_APPEAL,
                REASONS_FOR_APPEAL_SUBMITTED,
                AWAITING_CLARIFYING_QUESTIONS_ANSWERS,
                CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED,
                DECISION
            ).contains(this);
        } else {
            return this.equals(LISTING);
        }
    }
}
