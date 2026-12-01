package dev.onlynelchilling.redischat.service;

import dev.onlynelchilling.redischat.model.ChatFeatureVector;
import dev.onlynelchilling.redischat.model.ModerationScores;
import org.brain4j.core.Brain4J;
import org.brain4j.core.layer.impl.DenseLayer;
import org.brain4j.core.loss.Loss;
import org.brain4j.core.model.Model;
import org.brain4j.core.model.impl.Sequential;
import org.brain4j.core.structure.StatesCache;
import org.brain4j.core.training.optimizer.impl.GradientDescent;
import org.brain4j.math.activation.Activations;
import org.brain4j.math.data.ListDataSource;
import org.brain4j.math.data.Sample;
import org.brain4j.math.tensor.Tensor;
import org.brain4j.math.tensor.Tensors;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class Brain4jChatClassifier {

    private static final int INPUT_NEURONS = ChatFeatureVector.FEATURE_COUNT + 1;
    private static final int OUTPUT_NEURONS = 3;
    private static final int TRAINING_EPOCHS = 500;
    private static final Model DEFAULT_TRAINED_MODEL;

    static {
        Brain4J.disableLogging();
        Brain4J.useCPU();
        DEFAULT_TRAINED_MODEL = buildAndTrainModel();
    }

    private final AtomicReference<Model> modelRef;

    public Brain4jChatClassifier() {
        this.modelRef = new AtomicReference<>(DEFAULT_TRAINED_MODEL);
    }

    public ModerationScores classify(ChatFeatureVector features) {
        Model model = modelRef.get();
        Tensor input = toPaddedInputTensor(features);
        Tensor output = model.predict(new StatesCache(), input, false);
        float[] data = output.getData();
        float spamProbability = data.length > 0 ? clamp01(data[0]) : 0.0f;
        float toxicityProbability = data.length > 1 ? clamp01(data[1]) : 0.0f;
        return new ModerationScores(spamProbability, toxicityProbability);
    }

    public String brain4jVersion() {
        return Brain4J.version();
    }

    public int totalNeurons() {
        return modelRef.get().getTotalNeurons();
    }

    public int totalWeights() {
        return modelRef.get().getTotalWeights();
    }

    private static Tensor toPaddedInputTensor(ChatFeatureVector features) {
        return Tensors.vector(
                features.capsRatio(),
                features.repeatedCharRatio(),
                features.entropyDeficit(),
                features.symbolDensity(),
                features.toxicTokenScore(),
                features.urlScore(),
                features.similarityScore(),
                features.burstRateScore(),
                0.0f
        );
    }

    private static Model buildAndTrainModel() {
        Model model = new Sequential(
                new DenseLayer(INPUT_NEURONS, Activations.LINEAR),
                new DenseLayer(16, Activations.MISH),
                new DenseLayer(8, Activations.RELU),
                new DenseLayer(OUTPUT_NEURONS, Activations.SIGMOID)
        );
        model.setSeed(42);
        model.compile(Loss.BINARY_CROSS_ENTROPY, new GradientDescent(0.5));

        List<Sample> samples = buildTrainingDataset();
        ListDataSource dataSource = new ListDataSource(samples, false, samples.size());
        model.fit(dataSource, TRAINING_EPOCHS);
        return model;
    }

    private static List<Sample> buildTrainingDataset() {
        List<Sample> samples = new ArrayList<>(24);

        addSample(samples, 0.02f, 0.00f, 0.00f, 0.04f, 0.0f, 0.0f, 0.00f, 0.10f, 0.0f, 0.0f);
        addSample(samples, 0.10f, 0.12f, 0.05f, 0.08f, 0.0f, 0.0f, 0.10f, 0.20f, 0.0f, 0.0f);
        addSample(samples, 0.20f, 0.10f, 0.10f, 0.10f, 0.0f, 0.0f, 0.20f, 0.25f, 0.0f, 0.0f);
        addSample(samples, 0.00f, 0.00f, 0.00f, 0.02f, 0.0f, 0.0f, 0.05f, 0.15f, 0.0f, 0.0f);
        addSample(samples, 0.25f, 0.15f, 0.12f, 0.12f, 0.0f, 0.0f, 0.15f, 0.30f, 0.0f, 0.0f);
        addSample(samples, 0.05f, 0.12f, 0.00f, 0.05f, 0.0f, 0.0f, 0.00f, 0.05f, 0.0f, 0.0f);

        addSample(samples, 0.10f, 0.95f, 0.90f, 0.20f, 0.0f, 0.0f, 0.90f, 0.90f, 1.0f, 0.0f);
        addSample(samples, 0.20f, 0.85f, 0.80f, 0.35f, 0.0f, 0.0f, 0.95f, 0.85f, 1.0f, 0.0f);
        addSample(samples, 0.00f, 1.00f, 0.90f, 0.15f, 0.0f, 0.0f, 0.95f, 0.95f, 1.0f, 0.0f);
        addSample(samples, 0.50f, 0.75f, 0.75f, 0.50f, 0.0f, 0.0f, 0.92f, 0.80f, 1.0f, 0.0f);
        addSample(samples, 0.15f, 0.90f, 0.85f, 0.10f, 0.0f, 0.0f, 0.85f, 1.00f, 1.0f, 0.0f);
        addSample(samples, 0.30f, 0.80f, 0.82f, 0.60f, 0.0f, 0.0f, 0.90f, 0.90f, 1.0f, 0.0f);

        addSample(samples, 0.95f, 0.35f, 0.00f, 0.18f, 1.0f, 1.0f, 0.20f, 0.20f, 0.0f, 1.0f);
        addSample(samples, 0.90f, 0.30f, 0.10f, 0.25f, 1.0f, 0.0f, 0.15f, 0.25f, 0.0f, 1.0f);
        addSample(samples, 0.10f, 0.10f, 0.05f, 0.10f, 1.0f, 0.0f, 0.05f, 0.15f, 0.0f, 1.0f);
        addSample(samples, 0.80f, 0.15f, 0.10f, 0.30f, 0.0f, 1.0f, 0.10f, 0.20f, 0.0f, 1.0f);
        addSample(samples, 1.00f, 0.38f, 0.00f, 0.17f, 1.0f, 1.0f, 0.20f, 0.20f, 0.0f, 1.0f);
        addSample(samples, 0.40f, 0.05f, 0.05f, 0.15f, 1.0f, 1.0f, 0.05f, 0.10f, 0.0f, 1.0f);

        addSample(samples, 0.95f, 0.90f, 0.85f, 0.50f, 1.0f, 1.0f, 0.95f, 0.95f, 1.0f, 1.0f);
        addSample(samples, 0.90f, 0.85f, 0.80f, 0.45f, 1.0f, 0.0f, 0.90f, 0.90f, 1.0f, 1.0f);
        addSample(samples, 0.85f, 0.80f, 0.75f, 0.40f, 0.0f, 1.0f, 0.88f, 0.88f, 1.0f, 1.0f);
        addSample(samples, 1.00f, 0.95f, 0.90f, 0.60f, 1.0f, 1.0f, 1.00f, 1.00f, 1.0f, 1.0f);
        addSample(samples, 0.92f, 0.88f, 0.82f, 0.48f, 1.0f, 1.0f, 0.92f, 0.92f, 1.0f, 1.0f);
        addSample(samples, 0.88f, 0.82f, 0.78f, 0.42f, 1.0f, 0.0f, 0.85f, 0.85f, 1.0f, 1.0f);

        return samples;
    }

    private static void addSample(
            List<Sample> samples,
            float caps,
            float repeat,
            float entropy,
            float symbols,
            float toxic,
            float url,
            float similarity,
            float burst,
            float labelSpam,
            float labelToxic
    ) {
        Tensor input = Tensors.vector(caps, repeat, entropy, symbols, toxic, url, similarity, burst, 0.0f);
        Tensor label = Tensors.vector(labelSpam, labelToxic, 0.0f);
        samples.add(new Sample(input, label));
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value) || value < 0.0f) {
            return 0.0f;
        }
        if (value > 1.0f) {
            return 1.0f;
        }
        return value;
    }
}
