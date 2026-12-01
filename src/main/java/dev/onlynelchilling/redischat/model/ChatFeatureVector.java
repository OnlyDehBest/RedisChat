package dev.onlynelchilling.redischat.model;

import org.brain4j.math.tensor.Tensor;
import org.brain4j.math.tensor.Tensors;

public record ChatFeatureVector(
        float capsRatio,
        float repeatedCharRatio,
        float entropyDeficit,
        float symbolDensity,
        float toxicTokenScore,
        float urlScore,
        float similarityScore,
        float burstRateScore
) {
    public static final int FEATURE_COUNT = 8;

    public Tensor toTensor() {
        return Tensors.vector(
                capsRatio,
                repeatedCharRatio,
                entropyDeficit,
                symbolDensity,
                toxicTokenScore,
                urlScore,
                similarityScore,
                burstRateScore
        );
    }
}
