package com.example

import com.example.ml.EmailInput
import com.example.ml.PretrainedCorpus
import com.example.ml.SpamClassifierEngine
import org.junit.Assert.assertTrue
import org.junit.Test

class SpamClassifierTest {

    @Test
    fun baselineModelAchievesHighAccuracyOnValidationSplit() {
        val engine = SpamClassifierEngine()
        engine.fitBaseline(PretrainedCorpus.trainingEmails)

        val metrics = engine.evaluate(PretrainedCorpus.validationEmails, threshold = 0.50f)
        assertTrue("Expected accuracy >= 0.90, got ${metrics.accuracy}", metrics.accuracy >= 0.90f)
        assertTrue("Expected precision >= 0.90, got ${metrics.precision}", metrics.precision >= 0.90f)
        assertTrue("Expected recall >= 0.90, got ${metrics.recall}", metrics.recall >= 0.90f)
        assertTrue("Expected F1 >= 0.90, got ${metrics.f1Score}", metrics.f1Score >= 0.90f)
        assertTrue("Expected avg confidence in 0.5..1.0", metrics.avgConfidence in 0.50f..1.0f)
    }

    @Test
    fun userFeedbackShiftsSpamProbabilityAndIncrementsVersion() {
        val engine = SpamClassifierEngine()
        engine.fitBaseline(PretrainedCorpus.trainingEmails)

        val tricky = EmailInput(
            sender = "promo@gadget-weekly-news.com",
            subject = "Special limited flash sale 40% discount",
            body = "Limited offer for subscribers! Claim your bonus voucher today at our store."
        )
        val before = engine.classify(tricky)
        val vBefore = engine.modelVersion

        // User labels this email as SAFE
        engine.trainFromFeedback(tricky, targetIsSpam = false)
        val afterSafe = engine.classify(tricky)
        assertTrue(
            "Expected spam probability to drop after SAFE feedback (${before.spamProbability} -> ${afterSafe.spamProbability})",
            afterSafe.spamProbability < before.spamProbability
        )
        assertTrue("Expected version increment", engine.modelVersion == vBefore + 1)

        // Now train a different instance as SPAM
        val sneaky = EmailInput(
            sender = "team@vendor-invoice-check.co",
            subject = "Quick billing follow-up",
            body = "Please review the pending fee link and confirm your billing profile."
        )
        val beforeSpam = engine.classify(sneaky)
        engine.trainFromFeedback(sneaky, targetIsSpam = true)
        val afterSpam = engine.classify(sneaky)
        assertTrue(
            "Expected spam probability to rise after SPAM feedback (${beforeSpam.spamProbability} -> ${afterSpam.spamProbability})",
            afterSpam.spamProbability > beforeSpam.spamProbability
        )
    }
}
