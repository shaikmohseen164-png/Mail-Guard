package com.example.ml

data class EmailInput(
    val sender: String,
    val subject: String,
    val body: String
)

data class LabeledEmail(
    val sender: String,
    val subject: String,
    val body: String,
    val isSpam: Boolean,
    val category: String,
    val timestampOffsetMinutes: Long = 0L
)

data class ExtractedFeatures(
    val senderDomain: String,
    val tokenWeights: Map<String, Float>,
    val structuralSignals: List<RiskSignal>,
    val heuristicLogOdds: Float,
    val senderLogOdds: Float,
    val uppercaseRatio: Float,
    val exclamationCount: Int,
    val urlCount: Int
)

data class TokenContribution(
    val token: String,
    val displayLabel: String,
    val source: String, // "SUBJECT", "BODY", "SENDER", "HEURISTIC"
    val logOddsImpact: Float, // positive = spam, negative = safe
    val weight: Float,
    val isUserReinforced: Boolean = false
)

data class RiskSignal(
    val id: String,
    val title: String,
    val detail: String,
    val logOddsImpact: Float, // positive = raises spam risk, negative = indicates safe
    val isThreat: Boolean
)

data class ScoreBreakdown(
    val priorLogOdds: Float,
    val senderScore: Float,
    val subjectScore: Float,
    val bodyScore: Float,
    val heuristicScore: Float,
    val totalLogOdds: Float
)

enum class RiskTier(val label: String) {
    CRITICAL("Critical Spam"),
    HIGH("Likely Spam"),
    UNCERTAIN("Borderline"),
    LOW("Likely Safe"),
    VERIFIED("Verified Safe")
}

data class ClassificationResult(
    val spamProbability: Float, // 0f..1f
    val predictedSpam: Boolean,
    val confidence: Float, // confidence in the chosen verdict: 0.5f..1f
    val thresholdUsed: Float,
    val riskTier: RiskTier,
    val topContributions: List<TokenContribution>,
    val riskSignals: List<RiskSignal>,
    val breakdown: ScoreBreakdown
)

data class ConfusionMatrix(
    val truePositives: Int,
    val falsePositives: Int,
    val trueNegatives: Int,
    val falseNegatives: Int
) {
    val total: Int get() = truePositives + falsePositives + trueNegatives + falseNegatives
}

data class ConfidenceBucket(
    val label: String, // e.g. "50–60%"
    val spamCount: Int,
    val safeCount: Int
)

data class EvaluationMetrics(
    val confusionMatrix: ConfusionMatrix,
    val accuracy: Float,
    val precision: Float,
    val recall: Float,
    val f1Score: Float,
    val specificity: Float,
    val falsePositiveRate: Float,
    val avgConfidence: Float,
    val threshold: Float,
    val confidenceBuckets: List<ConfidenceBucket>
)

data class TokenStat(
    val token: String,
    val spamCount: Float,
    val hamCount: Float,
    val logOdds: Float,
    val isUserTouched: Boolean
)

data class ScanPreset(
    val id: String,
    val label: String,
    val badge: String,
    val isLikelySpam: Boolean,
    val sender: String,
    val subject: String,
    val body: String
)
