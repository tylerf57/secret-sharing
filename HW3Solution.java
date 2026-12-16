import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class HW3Solution {
    private static final int TEXT_PRIME = 257;
    private static final int FIELD_PRIME = 127;
    private static final int THRESHOLD = 3;
    private static final int TOTAL_SHARES = 5;
    private static final String DEFAULT_MESSAGE = "Meet me at the library at 8 PM.";
    private static final int[] DEFAULT_ARRAY = {10, 20, 30, 40, 50, 60, 70};

    private static final class Share {
        final int x;
        final int[] values;

        Share(int x, int[] values) {
            this.x = x;
            this.values = values;
        }
    }

    private static final class AveragedShare {
        final int x;
        final int value;

        AveragedShare(int x, int value) {
            this.x = x;
            this.value = value;
        }
    }

    private static final class RecoveryResult {
        final int[] shareIds;
        final int recoveredAverage;

        RecoveryResult(int[] shareIds, int recoveredAverage) {
            this.shareIds = shareIds;
            this.recoveredAverage = recoveredAverage;
        }
    }

    private static final class Problem1Result {
        final String message;
        final List<Share> shares;
        final int[] reconstructionIds;
        final String reconstructedText;
        final Path outputDir;

        Problem1Result(String message, List<Share> shares, int[] reconstructionIds, String reconstructedText, Path outputDir) {
            this.message = message;
            this.shares = shares;
            this.reconstructionIds = reconstructionIds;
            this.reconstructedText = reconstructedText;
            this.outputDir = outputDir;
        }
    }

    private static final class Problem2Result {
        final int[] inputArray;
        final List<Share> shares;
        final List<AveragedShare> averagedShares;
        final int directAverage;
        final List<RecoveryResult> recoveredAverages;
        final Path outputDir;

        Problem2Result(
                int[] inputArray,
                List<Share> shares,
                List<AveragedShare> averagedShares,
                int directAverage,
                List<RecoveryResult> recoveredAverages,
                Path outputDir
        ) {
            this.inputArray = inputArray;
            this.shares = shares;
            this.averagedShares = averagedShares;
            this.directAverage = directAverage;
            this.recoveredAverages = recoveredAverages;
            this.outputDir = outputDir;
        }
    }

    private static final class Options {
        String message = DEFAULT_MESSAGE;
        Path textFile = null;
        int[] array = Arrays.copyOf(DEFAULT_ARRAY, DEFAULT_ARRAY.length);
        Long seed = null;
        Path outputDir = Paths.get("demo_output");
    }

    public static void main(String[] args) throws IOException {
        Options options = parseArguments(args);
        String message = loadMessage(options);
        Files.createDirectories(options.outputDir);

        Random rng = options.seed == null ? new SecureRandom() : new Random(options.seed);

        Problem1Result problem1 = runProblem1(message, options.outputDir, rng);
        Problem2Result problem2 = runProblem2(options.array, options.outputDir, rng);

        String resultsText = buildResultsText(problem1, problem2, options.seed);
        Path resultsPath = options.outputDir.resolve("demo_results.txt");
        writeTextFile(resultsPath, resultsText);

        System.out.println(resultsText);
        System.out.println();
        System.out.println("Saved demo summary to: " + resultsPath.toAbsolutePath());
    }

    private static Options parseArguments(String[] args) {
        Options options = new Options();
        int index = 0;

        while (index < args.length) {
            String current = args[index];
            switch (current) {
                case "--message":
                    ensureRemainingArgs(args, index, 1, "--message requires a text value.");
                    options.message = args[index + 1];
                    index += 2;
                    break;
                case "--text-file":
                    ensureRemainingArgs(args, index, 1, "--text-file requires a path.");
                    options.textFile = Paths.get(args[index + 1]);
                    index += 2;
                    break;
                case "--seed":
                    ensureRemainingArgs(args, index, 1, "--seed requires an integer value.");
                    options.seed = Long.parseLong(args[index + 1]);
                    index += 2;
                    break;
                case "--output-dir":
                    ensureRemainingArgs(args, index, 1, "--output-dir requires a path.");
                    options.outputDir = Paths.get(args[index + 1]);
                    index += 2;
                    break;
                case "--array":
                    ensureRemainingArgs(args, index, 7, "--array requires exactly 7 integers.");
                    int[] values = new int[7];
                    for (int i = 0; i < 7; i++) {
                        values[i] = Integer.parseInt(args[index + 1 + i]);
                    }
                    options.array = values;
                    index += 8;
                    break;
                case "--help":
                case "-h":
                    printUsageAndExit();
                    return options;
                default:
                    throw new IllegalArgumentException("Unknown argument: " + current);
            }
        }

        return options;
    }

    private static void ensureRemainingArgs(String[] args, int index, int count, String message) {
        if (index + count >= args.length) {
            throw new IllegalArgumentException(message);
        }
    }

    private static void printUsageAndExit() {
        String usage = String.join(
                System.lineSeparator(),
                "Usage:",
                "  javac HW3Solution.java",
                "  java HW3Solution [--message <text> | --text-file <path>]",
                "                   [--array a1 a2 a3 a4 a5 a6 a7]",
                "                   [--seed <number>]",
                "                   [--output-dir <path>]"
        );
        System.out.println(usage);
        System.exit(0);
    }

    private static String loadMessage(Options options) throws IOException {
        if (options.textFile != null) {
            return Files.readString(options.textFile, StandardCharsets.UTF_8);
        }
        return options.message;
    }

    private static Problem1Result runProblem1(String message, Path outputDir, Random rng) throws IOException {
        int[] textValues = encodeTextToValues(message);
        List<Share> shares = generateShares(textValues, TEXT_PRIME, rng);

        Path problemDir = outputDir.resolve("problem1_text");
        Files.createDirectories(problemDir);
        writeTextFile(problemDir.resolve("input_message.txt"), message);

        for (Share share : shares) {
            writeTextFile(problemDir.resolve("share_" + share.x + ".json"), buildProblem1ShareJson(share));
        }

        int[] reconstructionIds = {1, 3, 5};
        List<Share> selectedShares = chooseShares(shares, reconstructionIds);
        int[] reconstructedValues = reconstructValues(selectedShares, TEXT_PRIME);
        String reconstructedText = decodeValuesToText(reconstructedValues);
        writeTextFile(problemDir.resolve("reconstructed_message.txt"), reconstructedText);

        if (!reconstructedText.equals(message)) {
            throw new IllegalStateException("Problem 1 reconstruction failed.");
        }

        return new Problem1Result(message, shares, reconstructionIds, reconstructedText, problemDir);
    }

    private static Problem2Result runProblem2(int[] numbers, Path outputDir, Random rng) throws IOException {
        validateProblem2Array(numbers);
        List<Share> shares = generateShares(numbers, FIELD_PRIME, rng);
        List<AveragedShare> averagedShares = new ArrayList<>();

        for (Share share : shares) {
            averagedShares.add(new AveragedShare(share.x, finiteFieldAverage(share.values, FIELD_PRIME)));
        }

        int directAverage = finiteFieldAverage(numbers, FIELD_PRIME);
        int[][] combinations = {{1, 3, 4}, {2, 4, 5}};
        List<RecoveryResult> recoveredAverages = new ArrayList<>();

        for (int[] combination : combinations) {
            int[][] points = new int[combination.length][2];
            for (int i = 0; i < combination.length; i++) {
                AveragedShare share = averagedShares.get(combination[i] - 1);
                points[i][0] = share.x;
                points[i][1] = share.value;
            }
            int recovered = lagrangeInterpolateAtZero(points, FIELD_PRIME);
            if (recovered != directAverage) {
                throw new IllegalStateException("Problem 2 reconstruction failed.");
            }
            recoveredAverages.add(new RecoveryResult(Arrays.copyOf(combination, combination.length), recovered));
        }

        Path problemDir = outputDir.resolve("problem2_average");
        Files.createDirectories(problemDir);
        writeTextFile(problemDir.resolve("array_shares.json"), buildProblem2Json(numbers, shares, averagedShares, directAverage, recoveredAverages));

        return new Problem2Result(
                Arrays.copyOf(numbers, numbers.length),
                shares,
                averagedShares,
                directAverage,
                recoveredAverages,
                problemDir
        );
    }

    private static List<Share> generateShares(int[] secretValues, int prime, Random rng) {
        for (int secret : secretValues) {
            if (secret < 0 || secret >= prime) {
                throw new IllegalArgumentException("Secret values must be in the field range.");
            }
        }

        int[][] shareMatrix = new int[TOTAL_SHARES][secretValues.length];
        for (int valueIndex = 0; valueIndex < secretValues.length; valueIndex++) {
            int[] coefficients = new int[THRESHOLD];
            coefficients[0] = secretValues[valueIndex];
            for (int coefficientIndex = 1; coefficientIndex < THRESHOLD; coefficientIndex++) {
                coefficients[coefficientIndex] = rng.nextInt(prime);
            }

            for (int xValue = 1; xValue <= TOTAL_SHARES; xValue++) {
                shareMatrix[xValue - 1][valueIndex] = evaluatePolynomial(coefficients, xValue, prime);
            }
        }

        List<Share> shares = new ArrayList<>();
        for (int i = 0; i < TOTAL_SHARES; i++) {
            shares.add(new Share(i + 1, Arrays.copyOf(shareMatrix[i], shareMatrix[i].length)));
        }
        return shares;
    }

    private static int evaluatePolynomial(int[] coefficients, int xValue, int prime) {
        int total = 0;
        for (int index = coefficients.length - 1; index >= 0; index--) {
            total = mod(total * xValue + coefficients[index], prime);
        }
        return total;
    }

    private static int[] reconstructValues(List<Share> shares, int prime) {
        if (shares.size() < THRESHOLD) {
            throw new IllegalArgumentException("At least 3 shares are required.");
        }

        int expectedLength = shares.get(0).values.length;
        int[] reconstructed = new int[expectedLength];

        for (int index = 0; index < expectedLength; index++) {
            int[][] points = new int[shares.size()][2];
            for (int pointIndex = 0; pointIndex < shares.size(); pointIndex++) {
                points[pointIndex][0] = shares.get(pointIndex).x;
                points[pointIndex][1] = shares.get(pointIndex).values[index];
            }
            reconstructed[index] = lagrangeInterpolateAtZero(points, prime);
        }

        return reconstructed;
    }

    private static int lagrangeInterpolateAtZero(int[][] points, int prime) {
        int total = 0;

        for (int i = 0; i < points.length; i++) {
            int currentX = points[i][0];
            int currentY = points[i][1];
            int numerator = 1;
            int denominator = 1;

            for (int j = 0; j < points.length; j++) {
                if (i == j) {
                    continue;
                }
                int otherX = points[j][0];
                numerator = mod(numerator * (-otherX), prime);
                denominator = mod(denominator * (currentX - otherX), prime);
            }

            int basisValue = mod(numerator * modInverse(denominator, prime), prime);
            total = mod(total + currentY * basisValue, prime);
        }

        return total;
    }

    private static int modInverse(int value, int prime) {
        value = mod(value, prime);
        if (value == 0) {
            throw new IllegalArgumentException("Zero does not have a multiplicative inverse.");
        }

        int t = 0;
        int newT = 1;
        int r = prime;
        int newR = value;

        while (newR != 0) {
            int quotient = r / newR;

            int tempT = t - quotient * newT;
            t = newT;
            newT = tempT;

            int tempR = r - quotient * newR;
            r = newR;
            newR = tempR;
        }

        if (r != 1) {
            throw new IllegalArgumentException("Inverse does not exist.");
        }

        return mod(t, prime);
    }

    private static int mod(int value, int prime) {
        int result = value % prime;
        return result < 0 ? result + prime : result;
    }

    private static int[] encodeTextToValues(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        int[] values = new int[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            values[i] = Byte.toUnsignedInt(bytes[i]);
        }
        return values;
    }

    private static String decodeValuesToText(int[] values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            if (values[i] < 0 || values[i] > 255) {
                throw new IllegalArgumentException("Byte values must stay in the range 0..255.");
            }
            bytes[i] = (byte) values[i];
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static List<Share> chooseShares(List<Share> shares, int[] shareIds) {
        List<Share> chosen = new ArrayList<>();
        for (int shareId : shareIds) {
            if (shareId < 1 || shareId > shares.size()) {
                throw new IllegalArgumentException("Share id out of range: " + shareId);
            }
            chosen.add(shares.get(shareId - 1));
        }
        return chosen;
    }

    private static int finiteFieldAverage(int[] values, int prime) {
        int sum = 0;
        for (int value : values) {
            sum = mod(sum + value, prime);
        }
        return mod(sum * modInverse(values.length, prime), prime);
    }

    private static void validateProblem2Array(int[] numbers) {
        if (numbers.length != 7) {
            throw new IllegalArgumentException("Problem 2 requires exactly 7 integers.");
        }
        for (int number : numbers) {
            if (number < 0 || number >= FIELD_PRIME) {
                throw new IllegalArgumentException("Problem 2 integers must be in the range 0..126.");
            }
        }
    }

    private static String buildResultsText(Problem1Result problem1, Problem2Result problem2, Long seed) {
        String ls = System.lineSeparator();
        StringBuilder builder = new StringBuilder();
        builder.append("ICSI 426/526 Homework 3 Demo Results").append(ls);
        builder.append("===================================").append(ls).append(ls);
        builder.append("Random seed: ").append(seed == null ? "system randomness" : seed).append(ls).append(ls);
        builder.append("Problem 1: Secret Sharing for Text").append(ls);
        builder.append("----------------------------------").append(ls);
        builder.append("Original message: ").append(problem1.message).append(ls).append(ls);

        for (Share share : problem1.shares) {
            builder.append("Share ").append(share.x).append(": ").append(Arrays.toString(share.values)).append(ls);
        }

        builder.append(ls);
        builder.append("Reconstruction used shares: ").append(Arrays.toString(problem1.reconstructionIds)).append(ls);
        builder.append("Reconstructed message: ").append(problem1.reconstructedText).append(ls);
        builder.append("Problem 1 output folder: ").append(problem1.outputDir).append(ls).append(ls);

        builder.append("Problem 2: Homomorphic Average Mod 127").append(ls);
        builder.append("--------------------------------------").append(ls);
        builder.append("Input array: ").append(Arrays.toString(problem2.inputArray)).append(ls).append(ls);

        for (Share share : problem2.shares) {
            builder.append("Share ").append(share.x).append(": ").append(Arrays.toString(share.values)).append(ls);
        }

        builder.append(ls).append("Averaged shares:").append(ls);
        for (AveragedShare averagedShare : problem2.averagedShares) {
            builder.append("x = ").append(averagedShare.x)
                    .append(", average share = ").append(averagedShare.value)
                    .append(ls);
        }

        builder.append(ls);
        builder.append("Direct plaintext average mod 127: ").append(problem2.directAverage).append(ls);
        for (RecoveryResult recovered : problem2.recoveredAverages) {
            builder.append("Recovered from shares ")
                    .append(Arrays.toString(recovered.shareIds))
                    .append(": ")
                    .append(recovered.recoveredAverage)
                    .append(ls);
        }
        builder.append("Problem 2 output folder: ").append(problem2.outputDir).append(ls).append(ls);
        builder.append("All checks passed.");
        return builder.toString();
    }

    private static String buildProblem1ShareJson(Share share) {
        String ls = System.lineSeparator();
        StringBuilder builder = new StringBuilder();
        builder.append("{").append(ls);
        builder.append("  \"scheme\": \"(3,5) Shamir Secret Sharing\",").append(ls);
        builder.append("  \"prime\": ").append(TEXT_PRIME).append(",").append(ls);
        builder.append("  \"threshold\": ").append(THRESHOLD).append(",").append(ls);
        builder.append("  \"encoding\": \"utf-8\",").append(ls);
        builder.append("  \"x\": ").append(share.x).append(",").append(ls);
        builder.append("  \"values\": ").append(toJsonArray(share.values)).append(ls);
        builder.append("}").append(ls);
        return builder.toString();
    }

    private static String buildProblem2Json(
            int[] numbers,
            List<Share> shares,
            List<AveragedShare> averagedShares,
            int directAverage,
            List<RecoveryResult> recoveredAverages
    ) {
        String ls = System.lineSeparator();
        StringBuilder builder = new StringBuilder();
        builder.append("{").append(ls);
        builder.append("  \"scheme\": \"(3,5) Shamir Secret Sharing\",").append(ls);
        builder.append("  \"prime\": ").append(FIELD_PRIME).append(",").append(ls);
        builder.append("  \"threshold\": ").append(THRESHOLD).append(",").append(ls);
        builder.append("  \"input_array\": ").append(toJsonArray(numbers)).append(",").append(ls);
        builder.append("  \"shares\": [").append(ls);
        for (int i = 0; i < shares.size(); i++) {
            Share share = shares.get(i);
            builder.append("    {\"x\": ").append(share.x).append(", \"values\": ").append(toJsonArray(share.values)).append("}");
            if (i < shares.size() - 1) {
                builder.append(",");
            }
            builder.append(ls);
        }
        builder.append("  ],").append(ls);
        builder.append("  \"averaged_shares\": [").append(ls);
        for (int i = 0; i < averagedShares.size(); i++) {
            AveragedShare share = averagedShares.get(i);
            builder.append("    {\"x\": ").append(share.x).append(", \"value\": ").append(share.value).append("}");
            if (i < averagedShares.size() - 1) {
                builder.append(",");
            }
            builder.append(ls);
        }
        builder.append("  ],").append(ls);
        builder.append("  \"direct_average_mod_127\": ").append(directAverage).append(",").append(ls);
        builder.append("  \"recovered_averages\": [").append(ls);
        for (int i = 0; i < recoveredAverages.size(); i++) {
            RecoveryResult result = recoveredAverages.get(i);
            builder.append("    {\"share_ids\": ").append(toJsonArray(result.shareIds))
                    .append(", \"recovered_average\": ").append(result.recoveredAverage).append("}");
            if (i < recoveredAverages.size() - 1) {
                builder.append(",");
            }
            builder.append(ls);
        }
        builder.append("  ]").append(ls);
        builder.append("}").append(ls);
        return builder.toString();
    }

    private static String toJsonArray(int[] values) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(values[i]);
        }
        builder.append("]");
        return builder.toString();
    }

    private static void writeTextFile(Path path, String content) throws IOException {
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }
}

