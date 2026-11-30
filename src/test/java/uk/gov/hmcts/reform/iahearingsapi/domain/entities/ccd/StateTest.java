package uk.gov.hmcts.reform.iahearingsapi.domain.entities.ccd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class StateTest {

    @Test
    void has_correct_values() {

        assertEquals("appealStarted", State.APPEAL_STARTED.toString());
        assertEquals("appealSubmitted", State.APPEAL_SUBMITTED.toString());
        assertEquals("appealSubmittedOutOfTime", State.APPEAL_SUBMITTED_OUT_OF_TIME.toString());
        assertEquals("pendingPayment", State.PENDING_PAYMENT.toString());
        assertEquals("awaitingRespondentEvidence", State.AWAITING_RESPONDENT_EVIDENCE.toString());
        assertEquals("caseBuilding", State.CASE_BUILDING.toString());
        assertEquals("caseUnderReview", State.CASE_UNDER_REVIEW.toString());
        assertEquals("respondentReview", State.RESPONDENT_REVIEW.toString());
        assertEquals("submitHearingRequirements", State.SUBMIT_HEARING_REQUIREMENTS.toString());
        assertEquals("listing", State.LISTING.toString());
        assertEquals("prepareForHearing", State.PREPARE_FOR_HEARING.toString());
        assertEquals("finalBundling", State.FINAL_BUNDLING.toString());
        assertEquals("preHearing", State.PRE_HEARING.toString());
        assertEquals("hearingAndOutcome", State.HEARING_AND_OUTCOME.toString());
        assertEquals("decided", State.DECIDED.toString());
        assertEquals("awaitingReasonsForAppeal", State.AWAITING_REASONS_FOR_APPEAL.toString());
        assertEquals("reasonsForAppealSubmitted", State.REASONS_FOR_APPEAL_SUBMITTED.toString());
        assertEquals("ftpaSubmitted", State.FTPA_SUBMITTED.toString());
        assertEquals("ftpaDecided", State.FTPA_DECIDED.toString());
        assertEquals("awaitingClarifyingQuestionsAnswers", State.AWAITING_CLARIFYING_QUESTIONS_ANSWERS.toString());
        assertEquals("clarifyingQuestionsAnswersSubmitted", State.CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED.toString());
        assertEquals("awaitingCmaRequirements", State.AWAITING_CMA_REQUIREMENTS.toString());
        assertEquals("cmaRequirementsSubmitted", State.CMA_REQUIREMENTS_SUBMITTED.toString());
        assertEquals("cmaAdjustmentsAgreed", State.CMA_ADJUSTMENTS_AGREED.toString());
        assertEquals("cmaListed", State.CMA_LISTED.toString());
        assertEquals("adjourned", State.ADJOURNED.toString());
        assertEquals("decision", State.DECISION.toString());
        assertEquals("ended", State.ENDED.toString());
        assertEquals("appealTakenOffline", State.APPEAL_TAKEN_OFFLINE.toString());
        assertEquals("applicationSubmitted", State.APPLICATION_SUBMITTED.toString());
        assertEquals("applicationStarted", State.APPLICATION_STARTED.toString());
        assertEquals("applicationStartedByLR", State.APPLICATION_STARTED_BY_LR.toString());
        assertEquals("applicationStartedByHO", State.APPLICATION_STARTED_BY_HO.toString());
        assertEquals("applicationEnded", State.APPLICATION_ENDED.toString());
        assertEquals("bailSummaryUploaded", State.BAIL_SUMMARY_UPLOADED.toString());
        assertEquals("unsignedDecision", State.UNSIGNED_DECISION.toString());
        assertEquals("decisionDecided", State.DECISION_DECIDED.toString());
        assertEquals("decisionConditionalBail", State.DECISION_CONDITIONAL_BAIL.toString());
        assertEquals("unknown", State.UNKNOWN.toString());
    }

    @Test
    void fail_if_changes_needed_after_modifying_class() {
        assertEquals(39, State.values().length);
    }

    @ParameterizedTest
    @EnumSource(value = State.class, names = {"AWAITING_RESPONDENT_EVIDENCE", "CASE_BUILDING", "CASE_UNDER_REVIEW",
        "RESPONDENT_REVIEW", "SUBMIT_HEARING_REQUIREMENTS", "LISTING", "PREPARE_FOR_HEARING", "FINAL_BUNDLING",
        "PRE_HEARING", "AWAITING_REASONS_FOR_APPEAL", "REASONS_FOR_APPEAL_SUBMITTED",
        "AWAITING_CLARIFYING_QUESTIONS_ANSWERS", "CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED",
        "DECISION"}, mode = EnumSource.Mode.EXCLUDE)
    void isValidListingState_should_be_false_24w(State state) {
        assertFalse(state.isValidListingState(true));
    }

    @ParameterizedTest
    @EnumSource(value = State.class, names = {"LISTING"}, mode = EnumSource.Mode.EXCLUDE)
    void isValidListingState_should_be_false_non_24w(State state) {
        assertFalse(state.isValidListingState(false));
    }

    @ParameterizedTest
    @EnumSource(value = State.class, names = {"AWAITING_RESPONDENT_EVIDENCE", "CASE_BUILDING", "CASE_UNDER_REVIEW",
        "RESPONDENT_REVIEW", "SUBMIT_HEARING_REQUIREMENTS", "LISTING", "PREPARE_FOR_HEARING", "FINAL_BUNDLING",
        "PRE_HEARING", "AWAITING_REASONS_FOR_APPEAL", "REASONS_FOR_APPEAL_SUBMITTED",
        "AWAITING_CLARIFYING_QUESTIONS_ANSWERS", "CLARIFYING_QUESTIONS_ANSWERS_SUBMITTED",
        "DECISION"})
    void isValidListingState_should_be_true_24w(State state) {
        assertTrue(state.isValidListingState(true));
    }

    @ParameterizedTest
    @EnumSource(value = State.class, names = {"LISTING"})
    void isValidListingState_should_be_true_non_24w(State state) {
        assertTrue(state.isValidListingState(false));
    }
}
