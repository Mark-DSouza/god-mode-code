package judging

import (
	_ "embed"
	"encoding/base64"
	"encoding/json"
	"fmt"
	"strings"

	"github.com/Mark-DSouza/god-mode-code/apps/judge/internal/pattern"
)

//go:embed harness.py
var harnessSource string

// payloadPlaceholder is what buildHarness swaps for the encoded payload. It
// sits inside a string literal in harness.py so the file stays valid Python and
// can be linted, read and reasoned about on its own.
const payloadPlaceholder = "__PAYLOAD__"

// harnessTest is one test as the harness sees it. Revealed carries the Example
// Test / Hidden Test distinction across the boundary: the harness has to know
// which failures it may describe, because it is the only side that sees them.
//
// This whole struct stays in the harness's own process. Only Call is passed on
// to the process that runs the submitted source.
type harnessTest struct {
	Name     string `json:"name"`
	Call     string `json:"call"`
	Expected string `json:"expected"`
	Revealed bool   `json:"revealed"`
}

type harnessPayload struct {
	Nonce  string        `json:"nonce"`
	Source string        `json:"source"`
	Tests  []harnessTest `json:"tests"`
}

// report is what the harness writes back on its private descriptor.
type report struct {
	Verdict string `json:"verdict"`
	Passed  int    `json:"passed"`
	Total   int    `json:"total"`
	Detail  string `json:"detail"`
	// ExampleTestFailures and HiddenTestsFailed are the harness's split of
	// what failed: Example Tests by name, Hidden Tests by number.
	ExampleTestFailures []ExampleTestFailure `json:"exampleTestFailures"`
	HiddenTestsFailed   int                  `json:"hiddenTestsFailed"`
	// KilledBySignal is non-zero when the process running the submitted source
	// was killed rather than exiting — which on this host means the memory cap,
	// since the OOM killer picks the process doing the allocating and that is
	// never the harness.
	KilledBySignal int `json:"killedBySignal"`
}

// buildHarness produces the complete Python program for one execution.
func buildHarness(p pattern.Pattern, source, nonce string) ([]byte, error) {
	tests := make([]harnessTest, 0, len(p.ExampleTests)+len(p.HiddenTests))
	// Example Tests first: they are the contract the player was shown, so when
	// submitted source is wrong in an obvious way the revealed failure is the one
	// they can act on.
	for _, test := range p.ExampleTests {
		tests = append(tests, harnessTest{
			Name: test.Name, Call: test.Call, Expected: test.Expected, Revealed: true,
		})
	}
	for _, test := range p.HiddenTests {
		tests = append(tests, harnessTest{
			Name: test.Name, Call: test.Call, Expected: test.Expected, Revealed: false,
		})
	}

	encoded, err := json.Marshal(harnessPayload{Nonce: nonce, Source: source, Tests: tests})
	if err != nil {
		return nil, fmt.Errorf("encoding the harness payload: %w", err)
	}

	program := strings.Replace(harnessSource, payloadPlaceholder,
		base64.StdEncoding.EncodeToString(encoded), 1)
	return []byte(program), nil
}

// findReport pulls the harness's report out of its output stream.
//
// It scans for the nonce rather than parsing the whole stream, because the
// stream may also carry a message from the container runtime — an image that
// will not pull, a flag the daemon rejected — and those are not JSON.
func findReport(raw []byte, nonce string) (report, bool) {
	for _, line := range strings.Split(string(raw), "\n") {
		encoded, found := strings.CutPrefix(strings.TrimSpace(line), nonce)
		if !found {
			continue
		}
		var r report
		if err := json.Unmarshal([]byte(encoded), &r); err != nil {
			continue
		}
		return r, true
	}
	return report{}, false
}
