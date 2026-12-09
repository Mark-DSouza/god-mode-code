package dev.markdsouza.godmodecode.integrity;

import dev.markdsouza.godmodecode.user.RecognitionCookie;
import dev.markdsouza.godmodecode.user.User;
import dev.markdsouza.godmodecode.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Walking away from a Challenge.
 *
 * One endpoint for both kinds of Challenge, because an Issue is one thing
 * whichever kind it was handed out for.
 */
@RestController
@RequestMapping("/api/issues")
@Tag(name = "Issues", description = "The server's record of a Challenge handed out")
public class IssueController {

    private final IssueRepository issues;
    private final UserService users;

    IssueController(IssueRepository issues, UserService users) {
        this.issues = issues;
        this.users = users;
    }

    @DeleteMapping("/{issueId}")
    @Operation(
            summary = "Abandon a Challenge without finishing it",
            description = """
                    What aborting a Run does. Nothing is recorded, and the Issue can no longer be \
                    answered — so a Passage read, abandoned and rehearsed cannot be submitted later \
                    (ADR-0003).

                    Always 204 for a recognised User: abandoning somebody else's Issue, or one that \
                    is already spent, changes nothing and says nothing about whether it exists.
                    """)
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Nothing live is held under that id any more"),
        @ApiResponse(responseCode = "401", description = "This browser is nobody yet", content = @Content)
    })
    public ResponseEntity<Void> abandon(
            @CookieValue(name = RecognitionCookie.NAME, required = false) String recognitionKey,
            @PathVariable UUID issueId) {
        Optional<User> user = Optional.ofNullable(recognitionKey).flatMap(users::recognise);
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        issues.abandon(issueId, user.get().id());
        return ResponseEntity.noContent().build();
    }
}
