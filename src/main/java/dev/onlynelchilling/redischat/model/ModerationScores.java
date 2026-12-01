package dev.onlynelchilling.redischat.model;

public record ModerationScores(
        float spamProbability,
        float toxicityProbability
) {
}
