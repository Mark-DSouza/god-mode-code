package dev.markdsouza.godmodecode.pattern;

import dev.markdsouza.godmodecode.judge.Judging;
import dev.markdsouza.godmodecode.judge.Verdict;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What a Solve Run tells the player about why it did not pass, and nothing more.
 *
 * The disclosure rule lives here and only here. An Example Test's failure is
 * shown in full; a Hidden Test's failure is a count (CONTEXT.md). The judge's
 * free-text {@code detail} is never passed through: everything the player sees
 * is read from the Pattern they were already shown, or is a count, or is the
 * name of an exception type.
 *
 * Not stored. It is a reading of one judging, returned once with the Run; the
 * history needs only the Verdict to say how many attempts a Pattern took.
 *
 * @param hiddenTestsFailed meaningful for a Failed Verdict. A Timeout or an
 *                          Error stopped before any test could fail, so it is
 *                          zero there and the Verdict says why.
 * @param fault             the exception type behind an Error Verdict. Only the
 *                          type: the message is the part that could carry a
 *                          value.
 */
@Schema(description = "Why a Solve Run did not pass: Example Test failures in full, Hidden Test failures as a count")
public record SolveFeedback(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<ExampleTestFailure> exampleTestFailures,
        @Schema(example = "2", requiredMode = Schema.RequiredMode.REQUIRED) int hiddenTestsFailed,
        @Schema(example = "4", requiredMode = Schema.RequiredMode.REQUIRED) int hiddenTestsTotal,
        @Schema(description = "The exception type behind an Error Verdict", example = "SyntaxError")
                String fault) {

    static SolveFeedback of(Pattern pattern, Judging judged) {
        Map<String, ExampleTest> shown = pattern.exampleTests().stream()
                .collect(Collectors.toMap(ExampleTest::name, Function.identity()));

        List<ExampleTestFailure> failures =
                Objects.requireNonNullElse(judged.exampleTestFailures(), List.<Judging.ExampleFailure>of()).stream()
                        // Only names this Pattern shows. Anything else the judge
                        // called an Example Test is a case the player never saw.
                        .filter(failure -> shown.containsKey(failure.name()))
                        .map(failure -> {
                            ExampleTest test = shown.get(failure.name());
                            return new ExampleTestFailure(
                                    test.name(), test.call(), test.expected(), Objects.toString(failure.detail(), ""));
                        })
                        .toList();

        return new SolveFeedback(
                failures,
                judged.hiddenTestsFailed(),
                Math.max(0, judged.testsTotal() - pattern.exampleTests().size()),
                judged.verdict() == Verdict.ERROR ? exceptionType(judged.detail()) : null);
    }

    /**
     * The type off the last line of a Python traceback — {@code NameError} from
     * {@code NameError: name 'x' is not defined}. The judge's own messages
     * ("execution exceeded the memory cap") are sentences, not identifiers, and
     * come back as null.
     */
    private static String exceptionType(String detail) {
        if (detail == null || detail.isBlank()) {
            return null;
        }
        String last = detail.strip().lines().reduce((first, second) -> second).orElse("");
        String type = last.split(":", 2)[0].strip();
        return type.matches("[A-Za-z_][\\w.]*") ? type : null;
    }
}
