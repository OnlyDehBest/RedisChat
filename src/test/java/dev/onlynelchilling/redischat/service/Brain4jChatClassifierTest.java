package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.model.ChatFeatureVector;
import dev.onlynelchilling.redischat.model.ModerationScores;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class Brain4jChatClassifierTest {

    private static Brain4jChatClassifier classifier;
    private static ChatFeatureExtractor featureExtractor;

    @BeforeAll
    static void setUpClass() {
        classifier = new Brain4jChatClassifier();
        featureExtractor = new ChatFeatureExtractor();
    }

    @Test
    void predictsLowSpamAndToxicityForNormalConversation() {
        ChatFeatureVector normalFeatures = featureExtractor.extract(
                "Ciao a tutti, qualcuno vuole fare un dungeon insieme?",
                List.of("free op", "hack client"),
                6,
                0.0f,
                0.1f
        );

        ModerationScores scores = classifier.classify(normalFeatures);

        assertTrue(scores.spamProbability() < 0.5f, "Expected low spam but got " + scores.spamProbability());
        assertTrue(scores.toxicityProbability() < 0.5f, "Expected low toxicity but got " + scores.toxicityProbability());
    }

    @Test
    void predictsHighToxicityForAbusiveAndLinkMessages() {
        ChatFeatureVector abusiveFeatures = featureExtractor.extract(
                "JOIN DISCORD.GG/HACKS FOR FREE OP NOW!!!!",
                List.of("free op", "hack client"),
                6,
                0.2f,
                0.2f
        );

        ModerationScores scores = classifier.classify(abusiveFeatures);

        assertTrue(scores.toxicityProbability() > 0.65f, "Expected high toxicity but got " + scores.toxicityProbability());
    }

    @Test
    void predictsHighSpamProbabilityForRepeatedBurstFloods() {
        ChatFeatureVector spamFeatures = featureExtractor.extract(
                "aaaaaaaaaaaaaaaaaaaaaaaaaaaa!!!!!",
                List.of("free op"),
                6,
                0.95f,
                0.95f
        );

        ModerationScores scores = classifier.classify(spamFeatures);

        assertTrue(scores.spamProbability() > 0.65f, "Expected high spam but got " + scores.spamProbability());
    }
}
