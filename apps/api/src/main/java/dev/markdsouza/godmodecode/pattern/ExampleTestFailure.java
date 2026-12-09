package dev.markdsouza.godmodecode.pattern;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An Example Test the submitted source did not satisfy, quoted back in full.
 *
 * In full because the player was shown this exact case before they started, so
 * nothing about it leaks (CONTEXT.md). The call and the expected answer are read
 * from the Pattern rather than from the judge: the judge only names which
 * Example Test failed, and a name that is not one of this Pattern's Example
 * Tests is dropped rather than repeated.
 *
 * @param detail what the source did instead — the value it returned, or the
 *               tail of the traceback it raised.
 */
@Schema(description = "An Example Test that was not satisfied, with its input and expected output in full")
public record ExampleTestFailure(
        @Schema(example = "the pair is the first two numbers", requiredMode = Schema.RequiredMode.REQUIRED)
                String name,
        @Schema(example = "pair_sum([2, 7, 11, 15], 9)", requiredMode = Schema.RequiredMode.REQUIRED)
                String call,
        @Schema(example = "[0, 1]", requiredMode = Schema.RequiredMode.REQUIRED) String expected,
        @Schema(
                        description = "What the submitted source did instead",
                        example = "expected [0, 1], got [7, 2]",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                String detail) {}
