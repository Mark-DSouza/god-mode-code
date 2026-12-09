-- V8 — the launch catalogue: seventeen more Patterns and thirty-five more
-- Passages, on top of V4 and V7.
--
-- Small on purpose. Nineteen Patterns across all eight Families (six Junior,
-- eight Senior, five Principal), about forty Quotes and fifteen Prose
-- Passages: enough that the site feels alive, few enough that each Challenge
-- gathers a Leaderboard rather than a handful of players spreading across
-- hundreds of empty ones.
--
-- Patterns
-- --------
--
-- The same rules as V7. Each has a counterpart under the same slug in
-- `apps/judge/internal/pattern/catalogue/`, and PatternCatalogueTest fails the
-- build if the two halves disagree about the Scaffold, the reference solution
-- or any test. Every one arrives inactive; the activation gate executes the
-- reference solution against the Pattern's own tests before anybody is given
-- it, and the judge's suite runs that same check in CI, so a broken test fails
-- the build rather than reaching a player.
--
-- Seniority is the difficulty of the technique, not the length of the answer:
-- a four-line rolling state is Senior because naming the states is the hard
-- part, and a nine-line bracket matcher is Junior because a stack is the
-- obvious tool.
--
-- The prompts are original descriptions of techniques. Curated interview lists
-- were used only as a syllabus of which techniques matter; no problem statement
-- is reproduced (ADR-0004).
--
-- Passages
-- --------
--
-- Prose is public domain: every Prose Passage was published before 1929, and
-- the one translation is Constance Garnett's of 1901. Quotes are short
-- attributed quotations. Same house rules as V4, enforced by V3's constraints:
-- printable ASCII (em dashes as `--`, curly quotes straightened, verse line
-- breaks as spaces) and an attribution on every one.
--
-- The lengths are spread deliberately. A Challenge's window is the Passage typed
-- at 20 WPM plus two minutes, never under ten minutes, which crosses the floor at
-- 800 characters (ADR-0003). The three longest Prose Passages are past it, so
-- expiry scaling with length is exercised by real content, not only by tests.
--
-- Dollar quoting throughout, for the reasons V4 and V7 give.

-- -------------------------------------------------------------- Patterns ----

INSERT INTO patterns (slug, name, family, seniority, prompt, scaffold, reference_solution) VALUES

('hash-map-frequency-count',
 $n$Count everything once, then ask$n$,
 'HASH_MAP',
 'JUNIOR',
 $p$Some questions about a sequence cannot be answered at the moment you reach an element, because the answer depends on what comes after it. The technique is to stop trying: make one pass that does nothing but tally how often each thing occurs, then make a second pass that asks the question with the whole tally in hand. Two linear passes beat one quadratic one.

Given a string, return the first character in it that occurs exactly once anywhere in the string. Uppercase and lowercase are different characters. Return an empty string when every character repeats.

A character that looks unique when you first meet it may turn up again at the very end -- which is exactly why the counting comes first.$p$,
 $s$def first_unrepeated(text):$s$,
 $r$    counts = {}
    for character in text:
        counts[character] = counts.get(character, 0) + 1
    for character in text:
        if counts[character] == 1:
            return character
    return ''$r$),

('hash-map-canonical-key',
 $n$File things under a key they all share$n$,
 'HASH_MAP',
 'SENIOR',
 $p$When things that should be treated as the same look different on the surface, comparing every pair is quadratic and fragile. The technique is to compute a canonical form -- one spelling that every equivalent thing reduces to -- and use it as a dictionary key. Everything that lands under the same key belongs together, and you only ever touched each item once.

Given a list of words, group together the words made of exactly the same letters, each letter used the same number of times. Letters are compared exactly, case included. Return the groups as a list of lists: groups in the order their first word appears, and words within a group in the order they appear.

The design question is entirely in the key. What could you compute from a word that two rearrangements of it would always agree on?$p$,
 $s$def group_by_letters(words):$s$,
 $r$    groups = {}
    for word in words:
        groups.setdefault(''.join(sorted(word)), []).append(word)
    return list(groups.values())$r$),

('two-pointers-converging',
 $n$Close in from both ends$n$,
 'TWO_POINTERS',
 'JUNIOR',
 $p$Order is information. When a list is sorted, a pointer at each end tells you the smallest and the largest thing you could still use, and comparing their combination against what you want tells you which end is wrong: too small, and the left end can only help by moving right; too big, and the right end can only help by moving left. Each step rules out an element for good, so the two pointers meet after one pass.

Given a list of numbers sorted from smallest to largest, and a target, return the two values that add up to the target, smaller first. If several pairs do, return the pair with the smallest first value. Two different positions are needed -- one number cannot pair with itself. Return an empty list when no pair works.

Convince yourself that moving the pointers inwards can never skip past the answer.$p$,
 $s$def pair_in_sorted(numbers, target):$s$,
 $r$    left, right = 0, len(numbers) - 1
    while left < right:
        total = numbers[left] + numbers[right]
        if total == target:
            return [numbers[left], numbers[right]]
        if total < target:
            left += 1
        else:
            right -= 1
    return []$r$),

('two-pointers-fast-slow',
 $n$A runner who laps a walker has found a loop$n$,
 'TWO_POINTERS',
 'SENIOR',
 $p$Two pointers walking the same path at different speeds can tell you things about its shape without remembering where they have been. If the path loops, the fast one must eventually land on the slow one; if it does not, the fast one falls off the end. Better still, once they meet, a pointer restarted from the beginning and one left at the meeting point, both stepping one at a time, meet again exactly where the loop begins.

You are given a list in which every slot holds the index of the slot that comes after it, or -1 where the chain stops. Starting from slot 0 and following the chain, return the index of the first slot that the chain visits a second time -- the entrance to its loop. Return -1 if the chain reaches a -1 instead.

A set of visited slots would answer this too. The technique answers it with two variables.$p$,
 $s$def loop_entry(links):$s$,
 $r$    slow = fast = 0
    while fast != -1 and links[fast] != -1:
        slow, fast = links[slow], links[links[fast]]
        if slow == fast:
            slow = 0
            while slow != fast:
                slow, fast = links[slow], links[fast]
            return slow
    return -1$r$),

('two-pointers-in-place-partition',
 $n$Three regions, one pass, no extra room$n$,
 'TWO_POINTERS',
 'SENIOR',
 $p$Partitioning in place keeps a few boundaries and an invariant about what lies between them. Here there are three: everything left of the first boundary is known to be low, everything right of the last is known to be high, and everything in between up to a scanning pointer is known to be middle. Each element the scan meets is swapped into the region it belongs to. The subtle part is which pointers advance after a swap -- an element swapped in from the unexplored end has not been looked at yet.

Given a list containing only the values 0, 1 and 2, rearrange it so all the 0s come first, then the 1s, then the 2s, and return it. Do it in a single pass, swapping elements within the list rather than counting and rebuilding.

Sorting would give the same answer. The point is to see why one pass is enough.$p$,
 $s$def sort_three_ways(colours):$s$,
 $r$    low, middle, high = 0, 0, len(colours) - 1
    while middle <= high:
        if colours[middle] == 0:
            colours[low], colours[middle] = colours[middle], colours[low]
            low, middle = low + 1, middle + 1
        elif colours[middle] == 2:
            colours[middle], colours[high] = colours[high], colours[middle]
            high -= 1
        else:
            middle += 1
    return colours$r$),

('sliding-window-fixed-width',
 $n$Slide the frame: one in, one out$n$,
 'SLIDING_WINDOW',
 'JUNIOR',
 $p$When you need a total over every stretch of a fixed length, recomputing each stretch from scratch repeats almost all of the work. Neighbouring stretches share everything but their ends. So keep a running total, and as the window moves one place to the right, add the element entering it and subtract the one leaving it. Every window costs the same small amount, however wide it is.

Given a list of numbers and a width between 1 and the length of the list, return the largest total of any run of exactly that many consecutive numbers.

Start with the very first window, then slide.$p$,
 $s$def best_run_of(numbers, width):$s$,
 $r$    total = sum(numbers[:width])
    best = total
    for right in range(width, len(numbers)):
        total += numbers[right] - numbers[right - width]
        best = max(best, total)
    return best$r$),

('stack-matched-pairs',
 $n$The last thing opened is the first thing closed$n$,
 'STACK',
 'JUNIOR',
 $p$Nesting has a shape a stack fits exactly: whatever was opened most recently must be closed before anything opened earlier. Push each opener as you meet it. Each closer must match whatever is on top, and pops it. Anything left on the stack at the end was opened and never closed.

Given a string, decide whether its brackets -- round (), square [] and curly {} -- are properly matched and nested. Every other character is ignored. Return True or False.

There are exactly three ways to fail. Find all of them.$p$,
 $s$def is_balanced(text):$s$,
 $r$    partner = {')': '(', ']': '[', '}': '{'}
    opened = []
    for character in text:
        if character in '([{':
            opened.append(character)
        elif character in partner:
            if not opened or opened.pop() != partner[character]:
                return False
    return not opened$r$),

('stack-monotonic',
 $n$Keep only the ones still waiting$n$,
 'STACK',
 'PRINCIPAL',
 $p$Some elements are still waiting for an answer that a later element will give. Keep them on a stack, and keep the stack in order: when a new element arrives, it answers every waiting element it beats, and those leave from the top until one is left that it does not beat. Because the stack stays sorted, the new element never has to look past the first one it fails to answer. Each element is pushed once and popped at most once, so the scan is linear even though one arrival can settle many.

Given a list of readings, return a list of the same length where each position says how many steps forward you must go to find a strictly higher reading, or 0 if none ever comes.

The stack should hold positions rather than readings. Think about why.$p$,
 $s$def waits_for_higher(readings):$s$,
 $r$    waits = [0] * len(readings)
    waiting = []
    for today, reading in enumerate(readings):
        while waiting and readings[waiting[-1]] < reading:
            earlier = waiting.pop()
            waits[earlier] = today - earlier
        waiting.append(today)
    return waits$r$),

('heap-bounded-k',
 $n$Keep a small heap of the best so far$n$,
 'HEAP',
 'SENIOR',
 $p$To find the k largest of many things you never need to sort them all. Keep a min-heap of at most k items: its top is the weakest of the current best, and so the one to evict. Each new item is pushed, and if the heap has grown past k, the smallest is popped. The heap never holds more than k, so each step costs the logarithm of k rather than of everything seen.

Given a list of numbers and a count k, return the k largest numbers, largest first. Repeated values count separately. A k of 0 asks for nothing.

It feels backwards to keep the largest values in a heap that surfaces the smallest. That is the trick.$p$,
 $s$import heapq


def largest_k(numbers, k):$s$,
 $r$    best = []
    for number in numbers:
        heapq.heappush(best, number)
        if len(best) > k:
            heapq.heappop(best)
    return sorted(best, reverse=True)$r$),

('heap-merge-streams',
 $n$Always take the smallest head$n$,
 'HEAP',
 'PRINCIPAL',
 $p$Several sorted sequences can be merged without comparing everything with everything. The next value out is always the smallest of the values currently at the front of each sequence, so keep exactly those fronts in a min-heap. Pop the smallest, emit it, and push the next value from the sequence it came from. The heap holds one entry per sequence, never more.

Given a list of lists, each sorted from smallest to largest, return a single sorted list containing every value from all of them. Some of the lists may be empty.

A heap entry needs to remember where it came from, and two entries with equal values must still be comparable.$p$,
 $s$import heapq


def merge_sorted(streams):$s$,
 $r$    heap = [(stream[0], which, 0) for which, stream in enumerate(streams) if stream]
    heapq.heapify(heap)
    merged = []
    while heap:
        value, which, position = heapq.heappop(heap)
        merged.append(value)
        if position + 1 < len(streams[which]):
            heapq.heappush(heap, (streams[which][position + 1], which, position + 1))
    return merged$r$),

('binary-search-boundary',
 $n$Find where the answer changes from no to yes$n$,
 'BINARY_SEARCH',
 'SENIOR',
 $p$Binary search is not really about finding a value. It is about finding a boundary: the point in an ordered range where some yes-or-no question flips from no to yes. Keep a range that is known to contain the boundary, test its middle, and throw away the half that cannot hold it. The hard part is never the idea; it is the edges -- whether the range is open or closed, and whether the middle stays in or goes out.

Given a list of numbers sorted from smallest to largest, and a target, return the first position whose value is at least the target. If no value is, return the length of the list -- the position the target would be inserted at.

With repeated values, the first of them is the answer, not any of them.$p$,
 $s$def first_at_least(numbers, target):$s$,
 $r$    low, high = 0, len(numbers)
    while low < high:
        middle = (low + high) // 2
        if numbers[middle] < target:
            low = middle + 1
        else:
            high = middle
    return low$r$),

('binary-search-on-answer',
 $n$Search the answers, not the input$n$,
 'BINARY_SEARCH',
 'PRINCIPAL',
 $p$Sometimes the input is not sorted at all, but the possible answers are. If you can cheaply check whether a candidate answer is good enough, and every answer above a good one is also good enough, then the good answers form a range with one boundary -- and binary search finds boundaries. The search runs over the answers; the input is only read inside the check.

You are given a list of job sizes in a fixed order and a number of workers. Each worker takes one unbroken run of consecutive jobs, and every job must be taken. Return the smallest possible size of the largest worker's load. A worker may be left with nothing.

Ask instead: given a limit, how few workers could do it without anyone exceeding the limit? A greedy pass answers that.$p$,
 $s$def smallest_heaviest_share(sizes, parts):$s$,
 $r$    low, high = max(sizes), sum(sizes)
    while low < high:
        limit = (low + high) // 2
        workers, load = 1, 0
        for size in sizes:
            if load + size > limit:
                workers, load = workers + 1, 0
            load += size
        if workers <= parts:
            high = limit
        else:
            low = limit + 1
    return low$r$),

('graph-bfs-levels',
 $n$Explore in rings, nearest first$n$,
 'GRAPH',
 'SENIOR',
 $p$Breadth-first search visits everything one step away, then everything two steps away, and so on outwards in rings. That ordering is the whole point: the first time it reaches a place, it has reached it by a shortest route, because every shorter route would have been explored in an earlier ring. A queue keeps the rings in order, and marking places as seen when they are queued stops anything being explored twice.

You are given a grid as a list of equal-length strings, where '.' is open and '#' is a wall. Starting in the top-left corner, moving one cell up, down, left or right at a time and only through open cells, return the fewest moves needed to reach the bottom-right corner, or -1 if it cannot be reached. Both corners are always open.

Depth-first search would find a way through. It would not, in general, find the shortest one.$p$,
 $s$from collections import deque


def fewest_moves(grid):$s$,
 $r$    rows, cols = len(grid), len(grid[0])
    queue, seen = deque([(0, 0, 0)]), {(0, 0)}
    while queue:
        row, col, moves = queue.popleft()
        if (row, col) == (rows - 1, cols - 1):
            return moves
        for r, c in ((row + 1, col), (row - 1, col), (row, col + 1), (row, col - 1)):
            if 0 <= r < rows and 0 <= c < cols and grid[r][c] == '.' and (r, c) not in seen:
                seen.add((r, c))
                queue.append((r, c, moves + 1))
    return -1$r$),

('graph-choose-unchoose',
 $n$Choose, explore, unchoose$n$,
 'GRAPH',
 'PRINCIPAL',
 $p$Backtracking walks a tree of partial decisions without ever building the tree. At each level, try every choice still allowed: make it, explore everything that follows from it, then undo it exactly before trying the next. The undo is what lets one shared record of the current state serve the whole search, and checking what is still allowed before descending is what keeps the tree small enough to walk.

Count the ways to place n chess queens on an n-by-n board so that no two share a row, a column or a diagonal. Return the count.

Place one queen per row. What do you need to remember about the queens already placed to know whether a square in the next row is safe?$p$,
 $s$def quiet_queens(n):$s$,
 $r$    taken = set()

    def place(row):
        if row == n:
            return 1
        count = 0
        for col in range(n):
            claims = {('col', col), ('down', row - col), ('up', row + col)}
            if not claims & taken:
                taken.update(claims)
                count += place(row + 1)
                taken.difference_update(claims)
        return count

    return place(0)$r$),

('graph-union-find',
 $n$Every group has one representative$n$,
 'GRAPH',
 'PRINCIPAL',
 $p$To know whether two things are already connected, give every group a single representative and point each member towards it. Two things are in the same group exactly when following the pointers from each arrives at the same representative; joining two groups is one pointer changed between their representatives. Shortening the paths as you follow them keeps every lookup close to constant time, no matter how the groups were joined.

There are count nodes, numbered from 0. Links arrive one at a time as pairs of nodes. Return the first link that joins two nodes which earlier links had already connected, as it was given. Return an empty list if every link joins something new.

A search from scratch after each link would work. The point is to never search at all.$p$,
 $s$def first_redundant_link(count, links):$s$,
 $r$    parent = list(range(count))

    def root(node):
        while parent[node] != node:
            parent[node] = parent[parent[node]]
            node = parent[node]
        return node

    for a, b in links:
        if root(a) == root(b):
            return [a, b]
        parent[root(a)] = root(b)
    return []$r$),

('dp-prefix-sums',
 $n$Pay for the totals once, answer every range$n$,
 'DYNAMIC_PROGRAMMING',
 'JUNIOR',
 $p$A running total remembers every sum from the start. Store it at each position -- including a zero before the first -- and the total of any stretch becomes one subtraction: the running total at its end, minus the running total just before its start. Building the table is one pass; every question after that is constant time.

Given a list of numbers and a list of queries, each a pair of positions [start, end] counted from 0 with both ends included, return the total of each queried stretch, in the order asked.

The zero at the front is not decoration. Try a query that starts at position 0 without it.$p$,
 $s$def range_totals(numbers, queries):$s$,
 $r$    running = [0]
    for number in numbers:
        running.append(running[-1] + number)
    return [running[end + 1] - running[start] for start, end in queries]$r$),

('dp-rolling-state',
 $n$Remember only what the next step needs$n$,
 'DYNAMIC_PROGRAMMING',
 'SENIOR',
 $p$Many dynamic programmes look like they need a table, but each entry only ever reads the one or two before it. Then the table can go: carry those one or two values forward as variables and update them together at each step. The hard part is naming the states honestly -- here, the best you can do if you take the current element, and the best if you leave it.

Given a row of non-negative numbers, choose some of them so that no two chosen numbers sit next to each other, and return the largest possible total. Choosing nothing is allowed.

Update both states from their old values at the same time, or one will read the other's new value.$p$,
 $s$def best_non_adjacent(values):$s$,
 $r$    take, skip = 0, 0
    for value in values:
        take, skip = skip + value, max(take, skip)
    return max(take, skip)$r$);

INSERT INTO pattern_tests (pattern_id, hidden, ordinal, name, call, expected)
SELECT p.id, t.hidden, t.ordinal, t.name, t.call, t.expected
FROM patterns p
JOIN (VALUES

    ('hash-map-frequency-count', false, 1,
     $t$the unique character is in the middle$t$, $t$first_unrepeated('swiss')$t$, $t$'w'$t$),
    ('hash-map-frequency-count', false, 2,
     $t$every character repeats$t$, $t$first_unrepeated('aabb')$t$, $t$''$t$),
    ('hash-map-frequency-count', true, 3,
     $t$nothing to count$t$, $t$first_unrepeated('')$t$, $t$''$t$),
    ('hash-map-frequency-count', true, 4,
     $t$a single character$t$, $t$first_unrepeated('z')$t$, $t$'z'$t$),
    ('hash-map-frequency-count', true, 5,
     $t$the first character repeats later$t$, $t$first_unrepeated('stress')$t$, $t$'t'$t$),
    ('hash-map-frequency-count', true, 6,
     $t$two candidates, the earlier one wins$t$, $t$first_unrepeated('abcabd')$t$, $t$'c'$t$),
    ('hash-map-frequency-count', true, 7,
     $t$case matters$t$, $t$first_unrepeated('Aa')$t$, $t$'A'$t$),
    ('hash-map-frequency-count', true, 8,
     $t$the answer is the last character of a long input$t$, $t$first_unrepeated('ab' * 5000 + 'c')$t$, $t$'c'$t$),

    ('hash-map-canonical-key', false, 1,
     $t$three groups of different sizes$t$, $t$group_by_letters(['listen', 'google', 'silent', 'enlist', 'gogole', 'cat'])$t$, $t$[['listen', 'silent', 'enlist'], ['google', 'gogole'], ['cat']]$t$),
    ('hash-map-canonical-key', false, 2,
     $t$no words at all$t$, $t$group_by_letters([])$t$, $t$[]$t$),
    ('hash-map-canonical-key', true, 3,
     $t$a single word$t$, $t$group_by_letters(['a'])$t$, $t$[['a']]$t$),
    ('hash-map-canonical-key', true, 4,
     $t$groups of different word lengths$t$, $t$group_by_letters(['ab', 'ba', 'abc', 'cab', 'bca', 'xyz'])$t$, $t$[['ab', 'ba'], ['abc', 'cab', 'bca'], ['xyz']]$t$),
    ('hash-map-canonical-key', true, 5,
     $t$empty words belong together$t$, $t$group_by_letters(['', ''])$t$, $t$[['', '']]$t$),
    ('hash-map-canonical-key', true, 6,
     $t$how many of each letter matters, not just which$t$, $t$group_by_letters(['aab', 'aba', 'abb'])$t$, $t$[['aab', 'aba'], ['abb']]$t$),
    ('hash-map-canonical-key', true, 7,
     $t$case matters$t$, $t$group_by_letters(['Tea', 'eat'])$t$, $t$[['Tea'], ['eat']]$t$),

    ('two-pointers-converging', false, 1,
     $t$the pair is in the middle$t$, $t$pair_in_sorted([1, 3, 4, 6, 8, 11], 10)$t$, $t$[4, 6]$t$),
    ('two-pointers-converging', false, 2,
     $t$no pair reaches the target$t$, $t$pair_in_sorted([1, 2, 3], 7)$t$, $t$[]$t$),
    ('two-pointers-converging', true, 3,
     $t$negative numbers$t$, $t$pair_in_sorted([-5, -2, 0, 3, 7], 1)$t$, $t$[-2, 3]$t$),
    ('two-pointers-converging', true, 4,
     $t$the same value at two positions$t$, $t$pair_in_sorted([2, 2], 4)$t$, $t$[2, 2]$t$),
    ('two-pointers-converging', true, 5,
     $t$several pairs work$t$, $t$pair_in_sorted([1, 2, 4, 5, 7, 8], 9)$t$, $t$[1, 8]$t$),
    ('two-pointers-converging', true, 6,
     $t$one number cannot pair with itself$t$, $t$pair_in_sorted([5], 10)$t$, $t$[]$t$),
    ('two-pointers-converging', true, 7,
     $t$the pair is at the far end of a long input$t$, $t$pair_in_sorted(list(range(0, 20000, 2)), 39994)$t$, $t$[19996, 19998]$t$),

    ('two-pointers-fast-slow', false, 1,
     $t$the loop starts after one step$t$, $t$loop_entry([1, 2, 3, 1])$t$, $t$1$t$),
    ('two-pointers-fast-slow', false, 2,
     $t$the chain ends$t$, $t$loop_entry([1, 2, -1])$t$, $t$-1$t$),
    ('two-pointers-fast-slow', true, 3,
     $t$the first slot points to itself$t$, $t$loop_entry([0])$t$, $t$0$t$),
    ('two-pointers-fast-slow', true, 4,
     $t$the chain ends immediately$t$, $t$loop_entry([-1])$t$, $t$-1$t$),
    ('two-pointers-fast-slow', true, 5,
     $t$a lead-in before the loop$t$, $t$loop_entry([1, 2, 3, 4, 5, 3])$t$, $t$3$t$),
    ('two-pointers-fast-slow', true, 6,
     $t$the whole chain is the loop$t$, $t$loop_entry([2, 0, 1])$t$, $t$0$t$),
    ('two-pointers-fast-slow', true, 7,
     $t$a loop the chain never reaches$t$, $t$loop_entry([2, 1, -1])$t$, $t$-1$t$),
    ('two-pointers-fast-slow', true, 8,
     $t$a long lead-in and a long loop$t$, $t$loop_entry(list(range(1, 1000)) + [500])$t$, $t$500$t$),

    ('two-pointers-in-place-partition', false, 1,
     $t$every value appears twice$t$, $t$sort_three_ways([2, 0, 2, 1, 1, 0])$t$, $t$[0, 0, 1, 1, 2, 2]$t$),
    ('two-pointers-in-place-partition', false, 2,
     $t$nothing to partition$t$, $t$sort_three_ways([])$t$, $t$[]$t$),
    ('two-pointers-in-place-partition', true, 3,
     $t$a single element$t$, $t$sort_three_ways([1])$t$, $t$[1]$t$),
    ('two-pointers-in-place-partition', true, 4,
     $t$exactly reversed$t$, $t$sort_three_ways([2, 1, 0])$t$, $t$[0, 1, 2]$t$),
    ('two-pointers-in-place-partition', true, 5,
     $t$only one value present$t$, $t$sort_three_ways([0, 0, 0])$t$, $t$[0, 0, 0]$t$),
    ('two-pointers-in-place-partition', true, 6,
     $t$no lows at all$t$, $t$sort_three_ways([2, 2, 1, 1])$t$, $t$[1, 1, 2, 2]$t$),
    ('two-pointers-in-place-partition', true, 7,
     $t$the boundary between lows and middles in a long input$t$, $t$sort_three_ways([2, 1, 0] * 3000)[2995:3005]$t$, $t$[0, 0, 0, 0, 0, 1, 1, 1, 1, 1]$t$),

    ('sliding-window-fixed-width', false, 1,
     $t$the best window is at the end$t$, $t$best_run_of([1, 4, 2, 10, 2, 3, 1, 0, 20], 4)$t$, $t$24$t$),
    ('sliding-window-fixed-width', false, 2,
     $t$one number, one window$t$, $t$best_run_of([5], 1)$t$, $t$5$t$),
    ('sliding-window-fixed-width', true, 3,
     $t$every number is negative$t$, $t$best_run_of([-3, -1, -2], 2)$t$, $t$-3$t$),
    ('sliding-window-fixed-width', true, 4,
     $t$the window is the whole list$t$, $t$best_run_of([3, 1, 4], 3)$t$, $t$8$t$),
    ('sliding-window-fixed-width', true, 5,
     $t$a width of one is the largest number$t$, $t$best_run_of([1, 2, 3, 4, 5], 1)$t$, $t$5$t$),
    ('sliding-window-fixed-width', true, 6,
     $t$a positive and its negative cancel out$t$, $t$best_run_of([0, 0, 7, -7, 0], 2)$t$, $t$7$t$),
    ('sliding-window-fixed-width', true, 7,
     $t$a long input$t$, $t$best_run_of(list(range(10000)), 3)$t$, $t$29994$t$),

    ('stack-matched-pairs', false, 1,
     $t$nested brackets of every kind among other characters$t$, $t$is_balanced('(a[b]{c})')$t$, $t$True$t$),
    ('stack-matched-pairs', false, 2,
     $t$a closer of the wrong kind$t$, $t$is_balanced('(]')$t$, $t$False$t$),
    ('stack-matched-pairs', true, 3,
     $t$nothing at all$t$, $t$is_balanced('')$t$, $t$True$t$),
    ('stack-matched-pairs', true, 4,
     $t$no brackets at all$t$, $t$is_balanced('no brackets at all')$t$, $t$True$t$),
    ('stack-matched-pairs', true, 5,
     $t$opened and never closed$t$, $t$is_balanced('((')$t$, $t$False$t$),
    ('stack-matched-pairs', true, 6,
     $t$closed and never opened$t$, $t$is_balanced('())')$t$, $t$False$t$),
    ('stack-matched-pairs', true, 7,
     $t$matched kinds, crossed nesting$t$, $t$is_balanced('([)]')$t$, $t$False$t$),
    ('stack-matched-pairs', true, 8,
     $t$deep, wide nesting$t$, $t$is_balanced('{[()()]}')$t$, $t$True$t$),
    ('stack-matched-pairs', true, 9,
     $t$a long run of nesting$t$, $t$is_balanced('(' * 5000 + ')' * 5000)$t$, $t$True$t$),

    ('stack-monotonic', false, 1,
     $t$a mixture of waits$t$, $t$waits_for_higher([3, 1, 4, 1, 5])$t$, $t$[2, 1, 2, 1, 0]$t$),
    ('stack-monotonic', false, 2,
     $t$nothing higher ever comes$t$, $t$waits_for_higher([5, 4, 3])$t$, $t$[0, 0, 0]$t$),
    ('stack-monotonic', true, 3,
     $t$no readings$t$, $t$waits_for_higher([])$t$, $t$[]$t$),
    ('stack-monotonic', true, 4,
     $t$a single reading$t$, $t$waits_for_higher([7])$t$, $t$[0]$t$),
    ('stack-monotonic', true, 5,
     $t$every reading is beaten by the next$t$, $t$waits_for_higher([1, 2, 3])$t$, $t$[1, 1, 0]$t$),
    ('stack-monotonic', true, 6,
     $t$equal is not higher$t$, $t$waits_for_higher([2, 2, 3])$t$, $t$[2, 1, 0]$t$),
    ('stack-monotonic', true, 7,
     $t$one arrival settles several$t$, $t$waits_for_higher([6, 1, 2, 3, 7])$t$, $t$[4, 1, 1, 1, 0]$t$),
    ('stack-monotonic', true, 8,
     $t$a long descent settled at the very end$t$, $t$waits_for_higher(list(range(5000, 0, -1)) + [9999])[:3]$t$, $t$[5000, 4999, 4998]$t$),

    ('heap-bounded-k', false, 1,
     $t$three of six$t$, $t$largest_k([3, 1, 5, 12, 2, 11], 3)$t$, $t$[12, 11, 5]$t$),
    ('heap-bounded-k', false, 2,
     $t$one of one$t$, $t$largest_k([4], 1)$t$, $t$[4]$t$),
    ('heap-bounded-k', true, 3,
     $t$repeated values count separately$t$, $t$largest_k([5, 5, 5, 1], 2)$t$, $t$[5, 5]$t$),
    ('heap-bounded-k', true, 4,
     $t$k is the whole list$t$, $t$largest_k([2, 1, 3], 3)$t$, $t$[3, 2, 1]$t$),
    ('heap-bounded-k', true, 5,
     $t$negative numbers$t$, $t$largest_k([-1, -7, -3], 2)$t$, $t$[-1, -3]$t$),
    ('heap-bounded-k', true, 6,
     $t$asking for nothing$t$, $t$largest_k([9, 8], 0)$t$, $t$[]$t$),
    ('heap-bounded-k', true, 7,
     $t$two of a long input$t$, $t$largest_k(list(range(100000)), 2)$t$, $t$[99999, 99998]$t$),

    ('heap-merge-streams', false, 1,
     $t$three interleaved streams$t$, $t$merge_sorted([[1, 4, 7], [2, 5, 8], [3, 6, 9]])$t$, $t$[1, 2, 3, 4, 5, 6, 7, 8, 9]$t$),
    ('heap-merge-streams', false, 2,
     $t$no streams$t$, $t$merge_sorted([])$t$, $t$[]$t$),
    ('heap-merge-streams', true, 3,
     $t$empty streams among others$t$, $t$merge_sorted([[], [1], []])$t$, $t$[1]$t$),
    ('heap-merge-streams', true, 4,
     $t$equal values in different streams$t$, $t$merge_sorted([[1, 1, 3], [1, 2]])$t$, $t$[1, 1, 1, 2, 3]$t$),
    ('heap-merge-streams', true, 5,
     $t$a single stream$t$, $t$merge_sorted([[-3, 0, 10]])$t$, $t$[-3, 0, 10]$t$),
    ('heap-merge-streams', true, 6,
     $t$single values out of order$t$, $t$merge_sorted([[5], [1], [3]])$t$, $t$[1, 3, 5]$t$),
    ('heap-merge-streams', true, 7,
     $t$streams of different lengths$t$, $t$merge_sorted([[1, 2, 3], [10, 20], [4]])$t$, $t$[1, 2, 3, 4, 10, 20]$t$),
    ('heap-merge-streams', true, 8,
     $t$a stretch from the middle of three long streams$t$, $t$merge_sorted([list(range(0, 3000, 3)), list(range(1, 3000, 3)), list(range(2, 3000, 3))])[1000:1005]$t$, $t$[1000, 1001, 1002, 1003, 1004]$t$),

    ('binary-search-boundary', false, 1,
     $t$the first of several equal values$t$, $t$first_at_least([1, 3, 3, 3, 5], 3)$t$, $t$1$t$),
    ('binary-search-boundary', false, 2,
     $t$larger than everything$t$, $t$first_at_least([1, 2, 3], 10)$t$, $t$3$t$),
    ('binary-search-boundary', true, 3,
     $t$an empty list$t$, $t$first_at_least([], 4)$t$, $t$0$t$),
    ('binary-search-boundary', true, 4,
     $t$smaller than everything$t$, $t$first_at_least([5, 6], 1)$t$, $t$0$t$),
    ('binary-search-boundary', true, 5,
     $t$every value is equal to the target$t$, $t$first_at_least([2, 2, 2, 2], 2)$t$, $t$0$t$),
    ('binary-search-boundary', true, 6,
     $t$the target falls between two values$t$, $t$first_at_least([1, 2, 4, 8], 5)$t$, $t$3$t$),
    ('binary-search-boundary', true, 7,
     $t$a long input$t$, $t$first_at_least(list(range(0, 400000, 2)), 123457)$t$, $t$61729$t$),

    ('binary-search-on-answer', false, 1,
     $t$two workers$t$, $t$smallest_heaviest_share([4, 1, 3, 9, 2], 2)$t$, $t$11$t$),
    ('binary-search-on-answer', false, 2,
     $t$one job each$t$, $t$smallest_heaviest_share([5, 5, 5], 3)$t$, $t$5$t$),
    ('binary-search-on-answer', true, 3,
     $t$a single job$t$, $t$smallest_heaviest_share([10], 1)$t$, $t$10$t$),
    ('binary-search-on-answer', true, 4,
     $t$one worker takes everything$t$, $t$smallest_heaviest_share([1, 2, 3, 4, 5], 1)$t$, $t$15$t$),
    ('binary-search-on-answer', true, 5,
     $t$more workers than jobs$t$, $t$smallest_heaviest_share([2, 3], 5)$t$, $t$3$t$),
    ('binary-search-on-answer', true, 6,
     $t$the split falls after the third job$t$, $t$smallest_heaviest_share([1, 2, 3, 4, 5], 2)$t$, $t$9$t$),
    ('binary-search-on-answer', true, 7,
     $t$greedy cutting is not the same as an even split$t$, $t$smallest_heaviest_share([6, 2, 2, 6, 2], 3)$t$, $t$8$t$),
    ('binary-search-on-answer', true, 8,
     $t$many small jobs$t$, $t$smallest_heaviest_share([1] * 5000, 7)$t$, $t$715$t$),

    ('graph-bfs-levels', false, 1,
     $t$a route around one wall$t$, $t$fewest_moves(['..#', '#..', '...'])$t$, $t$4$t$),
    ('graph-bfs-levels', false, 2,
     $t$walled off$t$, $t$fewest_moves(['.#', '#.'])$t$, $t$-1$t$),
    ('graph-bfs-levels', true, 3,
     $t$the start is the finish$t$, $t$fewest_moves(['.'])$t$, $t$0$t$),
    ('graph-bfs-levels', true, 4,
     $t$a single corridor$t$, $t$fewest_moves(['....'])$t$, $t$3$t$),
    ('graph-bfs-levels', true, 5,
     $t$an open square$t$, $t$fewest_moves(['..', '..'])$t$, $t$2$t$),
    ('graph-bfs-levels', true, 6,
     $t$the only route doubles back$t$, $t$fewest_moves(['.#...', '.#.#.', '...#.'])$t$, $t$10$t$),
    ('graph-bfs-levels', true, 7,
     $t$a wall right across$t$, $t$fewest_moves(['...', '###', '...'])$t$, $t$-1$t$),
    ('graph-bfs-levels', true, 8,
     $t$a large open grid$t$, $t$fewest_moves(['.' * 60] * 60)$t$, $t$118$t$),

    ('graph-choose-unchoose', false, 1,
     $t$a four-by-four board$t$, $t$quiet_queens(4)$t$, $t$2$t$),
    ('graph-choose-unchoose', false, 2,
     $t$a single square$t$, $t$quiet_queens(1)$t$, $t$1$t$),
    ('graph-choose-unchoose', true, 3,
     $t$two by two is impossible$t$, $t$quiet_queens(2)$t$, $t$0$t$),
    ('graph-choose-unchoose', true, 4,
     $t$three by three is impossible$t$, $t$quiet_queens(3)$t$, $t$0$t$),
    ('graph-choose-unchoose', true, 5,
     $t$five by five$t$, $t$quiet_queens(5)$t$, $t$10$t$),
    ('graph-choose-unchoose', true, 6,
     $t$six by six has fewer than five$t$, $t$quiet_queens(6)$t$, $t$4$t$),
    ('graph-choose-unchoose', true, 7,
     $t$the full chessboard$t$, $t$quiet_queens(8)$t$, $t$92$t$),

    ('graph-union-find', false, 1,
     $t$the link that closes a triangle$t$, $t$first_redundant_link(4, [[0, 1], [1, 2], [2, 0], [2, 3]])$t$, $t$[2, 0]$t$),
    ('graph-union-find', false, 2,
     $t$every link joins something new$t$, $t$first_redundant_link(3, [[0, 1], [1, 2]])$t$, $t$[]$t$),
    ('graph-union-find', true, 3,
     $t$no links at all$t$, $t$first_redundant_link(1, [])$t$, $t$[]$t$),
    ('graph-union-find', true, 4,
     $t$the same link twice$t$, $t$first_redundant_link(2, [[0, 1], [1, 0]])$t$, $t$[1, 0]$t$),
    ('graph-union-find', true, 5,
     $t$groups formed separately, then joined$t$, $t$first_redundant_link(5, [[0, 1], [2, 3], [1, 2], [3, 4], [4, 0]])$t$, $t$[4, 0]$t$),
    ('graph-union-find', true, 6,
     $t$a node linked to itself$t$, $t$first_redundant_link(3, [[1, 1]])$t$, $t$[1, 1]$t$),
    ('graph-union-find', true, 7,
     $t$connected through a link given later than both ends$t$, $t$first_redundant_link(6, [[0, 1], [2, 3], [4, 5], [1, 3], [0, 2]])$t$, $t$[0, 2]$t$),
    ('graph-union-find', true, 8,
     $t$a long chain closed into a ring$t$, $t$first_redundant_link(2000, [[i, i + 1] for i in range(1999)] + [[1999, 0]])$t$, $t$[1999, 0]$t$),

    ('dp-prefix-sums', false, 1,
     $t$three overlapping stretches$t$, $t$range_totals([3, 1, 4, 1, 5, 9], [[0, 2], [2, 5], [4, 4]])$t$, $t$[8, 19, 5]$t$),
    ('dp-prefix-sums', false, 2,
     $t$one number, one query$t$, $t$range_totals([7], [[0, 0]])$t$, $t$[7]$t$),
    ('dp-prefix-sums', true, 3,
     $t$no queries$t$, $t$range_totals([1, 2, 3], [])$t$, $t$[]$t$),
    ('dp-prefix-sums', true, 4,
     $t$negative numbers$t$, $t$range_totals([-2, 5, -1], [[0, 1], [1, 2], [0, 2]])$t$, $t$[3, 4, 2]$t$),
    ('dp-prefix-sums', true, 5,
     $t$everything is zero$t$, $t$range_totals([0, 0, 0], [[0, 2]])$t$, $t$[0]$t$),
    ('dp-prefix-sums', true, 6,
     $t$totals larger than any single number$t$, $t$range_totals(list(range(100000)), [[0, 99999], [50000, 50000], [1, 3]])$t$, $t$[4999950000, 50000, 6]$t$),

    ('dp-rolling-state', false, 1,
     $t$the two ends$t$, $t$best_non_adjacent([5, 1, 1, 5])$t$, $t$10$t$),
    ('dp-rolling-state', false, 2,
     $t$nothing to choose$t$, $t$best_non_adjacent([])$t$, $t$0$t$),
    ('dp-rolling-state', true, 3,
     $t$a single number$t$, $t$best_non_adjacent([4])$t$, $t$4$t$),
    ('dp-rolling-state', true, 4,
     $t$skipping two in a row pays$t$, $t$best_non_adjacent([2, 1, 1, 2])$t$, $t$4$t$),
    ('dp-rolling-state', true, 5,
     $t$two large values far apart$t$, $t$best_non_adjacent([10, 1, 1, 10, 1])$t$, $t$20$t$),
    ('dp-rolling-state', true, 6,
     $t$every other number$t$, $t$best_non_adjacent([3, 2, 5, 10, 7])$t$, $t$15$t$),
    ('dp-rolling-state', true, 7,
     $t$one number beats both neighbours$t$, $t$best_non_adjacent([1, 100, 1])$t$, $t$100$t$),
    ('dp-rolling-state', true, 8,
     $t$a long row of ones$t$, $t$best_non_adjacent([1] * 10001)$t$, $t$5001$t$)

) AS t (slug, hidden, ordinal, name, call, expected) ON t.slug = p.slug;

-- -------------------------------------------------------------- Passages ----

INSERT INTO passages (discipline, text, attribution) VALUES

-- ---------------------------------------------------------------- Quotes ----

('QUOTES',
 $q$We hold these truths to be self-evident, that all men are created equal, that they are endowed by their Creator with certain unalienable Rights, that among these are Life, Liberty and the pursuit of Happiness. That to secure these rights, Governments are instituted among Men, deriving their just powers from the consent of the governed, That whenever any Form of Government becomes destructive of these ends, it is the Right of the People to alter or to abolish it, and to institute new Government, laying its foundation on such principles and organizing its powers in such form, as to them shall seem most likely to effect their Safety and Happiness.$q$,
 $q$The Declaration of Independence, 1776$q$),

('QUOTES',
 $q$Is life so dear, or peace so sweet, as to be purchased at the price of chains and slavery? Forbid it, Almighty God! I know not what course others may take; but as for me, give me liberty or give me death!$q$,
 $q$Patrick Henry, speech to the Second Virginia Convention, 1775$q$),

('QUOTES',
 $q$With malice toward none, with charity for all, with firmness in the right as God gives us to see the right, let us strive on to finish the work we are in, to bind up the nation's wounds, to care for him who shall have borne the battle and for his widow and his orphan, to do all which may achieve and cherish a just and lasting peace among ourselves and with all nations.$q$,
 $q$Abraham Lincoln, Second Inaugural Address, 1865$q$),

('QUOTES',
 $q$A house divided against itself cannot stand. I believe this government cannot endure, permanently half slave and half free. I do not expect the Union to be dissolved -- I do not expect the house to fall -- but I do expect it will cease to be divided.$q$,
 $q$Abraham Lincoln, House Divided speech, 1858$q$),

('QUOTES',
 $q$To be, or not to be, that is the question: Whether 'tis nobler in the mind to suffer The slings and arrows of outrageous fortune, Or to take arms against a sea of troubles And by opposing end them.$q$,
 $q$William Shakespeare, Hamlet$q$),

('QUOTES',
 $q$All the world's a stage, And all the men and women merely players; They have their exits and their entrances; And one man in his time plays many parts, His acts being seven ages.$q$,
 $q$William Shakespeare, As You Like It$q$),

('QUOTES',
 $q$Life's but a walking shadow, a poor player, That struts and frets his hour upon the stage, And then is heard no more: it is a tale Told by an idiot, full of sound and fury, Signifying nothing.$q$,
 $q$William Shakespeare, Macbeth$q$),

('QUOTES',
 $q$A foolish consistency is the hobgoblin of little minds, adored by little statesmen and philosophers and divines. With consistency a great soul has simply nothing to do.$q$,
 $q$Ralph Waldo Emerson, Self-Reliance, 1841$q$),

('QUOTES',
 $q$To believe your own thought, to believe that what is true for you in your private heart is true for all men, -- that is genius.$q$,
 $q$Ralph Waldo Emerson, Self-Reliance, 1841$q$),

('QUOTES',
 $q$If a man does not keep pace with his companions, perhaps it is because he hears a different drummer. Let him step to the music which he hears, however measured or far away.$q$,
 $q$Henry David Thoreau, Walden, 1854$q$),

('QUOTES',
 $q$The truth is rarely pure and never simple. Modern life would be very tedious if it were either, and modern literature a complete impossibility!$q$,
 $q$Oscar Wilde, The Importance of Being Earnest, 1895$q$),

('QUOTES',
 $q$There is grandeur in this view of life, with its several powers, having been originally breathed into a few forms or into one; and that, whilst this planet has gone cycling on according to the fixed law of gravity, from so simple a beginning endless forms most beautiful and most wonderful have been, and are being, evolved.$q$,
 $q$Charles Darwin, On the Origin of Species, 1859$q$),

('QUOTES',
 $q$I do not know what I may appear to the world, but to myself I seem to have been only like a boy playing on the sea-shore, and diverting myself in now and then finding a smoother pebble or a prettier shell than ordinary, whilst the great ocean of truth lay all undiscovered before me.$q$,
 $q$Isaac Newton, as recorded in Spence's Anecdotes$q$),

('QUOTES',
 $q$On two occasions I have been asked, 'Pray, Mr. Babbage, if you put into the machine wrong figures, will the right answers come out?' I am not able rightly to apprehend the kind of confusion of ideas that could provoke such a question.$q$,
 $q$Charles Babbage, Passages from the Life of a Philosopher, 1864$q$),

('QUOTES',
 $q$When you can measure what you are speaking about, and express it in numbers, you know something about it; but when you cannot measure it, when you cannot express it in numbers, your knowledge is of a meagre and unsatisfactory kind.$q$,
 $q$Lord Kelvin, lecture on Electrical Units of Measurement, 1883$q$),

('QUOTES',
 $q$We may say most aptly that the Analytical Engine weaves algebraical patterns just as the Jacquard-loom weaves flowers and leaves.$q$,
 $q$Ada Lovelace, Notes on the Analytical Engine, 1843$q$),

('QUOTES',
 $q$If there is no struggle there is no progress. Those who profess to favor freedom and yet deprecate agitation are men who want crops without plowing up the ground; they want rain without thunder and lightning.$q$,
 $q$Frederick Douglass, West India Emancipation speech, 1857$q$),

('QUOTES',
 $q$These are the times that try men's souls. The summer soldier and the sunshine patriot will, in this crisis, shrink from the service of their country; but he that stands by it now, deserves the love and thanks of man and woman.$q$,
 $q$Thomas Paine, The American Crisis, 1776$q$),

('QUOTES',
 $q$Begin the morning by saying to thyself, I shall meet with the busy-body, the ungrateful, arrogant, deceitful, envious, unsocial. All these things happen to them by reason of their ignorance of what is good and evil.$q$,
 $q$Marcus Aurelius, Meditations, translated by George Long$q$),

('QUOTES',
 $q$No man is an island, entire of itself; every man is a piece of the continent, a part of the main. If a clod be washed away by the sea, Europe is the less, as well as if a promontory were, as well as if a manor of thy friend's or of thine own were: any man's death diminishes me, because I am involved in mankind, and therefore never send to know for whom the bell tolls; it tolls for thee.$q$,
 $q$John Donne, Devotions upon Emergent Occasions, 1624$q$),

('QUOTES',
 $q$It was we, the people; not we, the white male citizens; nor yet we, the male citizens; but we, the whole people, who formed the Union.$q$,
 $q$Susan B. Anthony, speech after her arrest for voting, 1873$q$),

('QUOTES',
 $q$Reading maketh a full man; conference a ready man; and writing an exact man. And therefore, if a man write little, he had need have a great memory; if he confer little, he had need have a present wit.$q$,
 $q$Francis Bacon, Of Studies, 1625$q$),

('QUOTES',
 $q$Some books are to be tasted, others to be swallowed, and some few to be chewed and digested; that is, some books are to be read only in parts; others to be read, but not curiously; and some few to be read wholly, and with diligence and attention.$q$,
 $q$Francis Bacon, Of Studies, 1625$q$),

('QUOTES',
 $q$A little learning is a dangerous thing; Drink deep, or taste not the Pierian spring: There shallow draughts intoxicate the brain, And drinking largely sobers us again.$q$,
 $q$Alexander Pope, An Essay on Criticism, 1711$q$),

('QUOTES',
 $q$'My name is Ozymandias, King of Kings; Look on my Works, ye Mighty, and despair!' Nothing beside remains. Round the decay Of that colossal Wreck, boundless and bare The lone and level sands stretch far away.$q$,
 $q$Percy Bysshe Shelley, Ozymandias, 1818$q$),

('QUOTES',
 $q$A thing of beauty is a joy for ever: Its loveliness increases; it will never Pass into nothingness; but still will keep A bower quiet for us, and a sleep Full of sweet dreams, and health, and quiet breathing.$q$,
 $q$John Keats, Endymion, 1818$q$),

('QUOTES',
 $q$Though much is taken, much abides; and though We are not now that strength which in old days Moved earth and heaven, that which we are, we are; One equal temper of heroic hearts, Made weak by time and fate, but strong in will To strive, to seek, to find, and not to yield.$q$,
 $q$Alfred, Lord Tennyson, Ulysses, 1842$q$),

('QUOTES',
 $q$To see a World in a Grain of Sand And a Heaven in a Wild Flower, Hold Infinity in the palm of your hand And Eternity in an hour.$q$,
 $q$William Blake, Auguries of Innocence$q$),

('QUOTES',
 $q$And it ought to be remembered that there is nothing more difficult to take in hand, more perilous to conduct, or more uncertain in its success, than to take the lead in the introduction of a new order of things.$q$,
 $q$Niccolo Machiavelli, The Prince, translated by W. K. Marriott$q$),

('QUOTES',
 $q$Far better is it to dare mighty things, to win glorious triumphs, even though checkered by failure, than to take rank with those poor spirits who neither enjoy much nor suffer much, because they live in the gray twilight that knows not victory nor defeat.$q$,
 $q$Theodore Roosevelt, The Strenuous Life, 1899$q$),

-- ----------------------------------------------------------------- Prose ----

('PROSE',
 $q$Happy families are all alike; every unhappy family is unhappy in its own way. Everything was in confusion in the Oblonskys' house.$q$,
 $q$Leo Tolstoy, Anna Karenina, translated by Constance Garnett, 1901$q$),

('PROSE',
 $q$Alice was beginning to get very tired of sitting by her sister on the bank, and of having nothing to do: once or twice she had peeped into the book her sister was reading, but it had no pictures or conversations in it, 'and what is the use of a book,' thought Alice 'without pictures or conversations?' So she was considering in her own mind (as well as she could, for the hot day made her feel very sleepy and stupid), whether the pleasure of making a daisy-chain would be worth the trouble of getting up and picking the daisies, when suddenly a White Rabbit with pink eyes ran close by her.$q$,
 $q$Lewis Carroll, Alice's Adventures in Wonderland, 1865$q$),

('PROSE',
 $q$Marley was dead: to begin with. There is no doubt whatever about that. The register of his burial was signed by the clergyman, the clerk, the undertaker, and the chief mourner. Scrooge signed it: and Scrooge's name was good upon 'Change, for anything he chose to put his hand to. Old Marley was as dead as a door-nail. Mind! I don't mean to say that I know, of my own knowledge, what there is particularly dead about a door-nail. I might have been inclined, myself, to regard a coffin-nail as the deadest piece of ironmongery in the trade. But the wisdom of our ancestors is in the simile; and my unhallowed hands shall not disturb it, or the Country's done for. You will therefore permit me to repeat, emphatically, that Marley was as dead as a door-nail. Scrooge knew he was dead? Of course he did. How could it be otherwise?$q$,
 $q$Charles Dickens, A Christmas Carol, 1843$q$),

('PROSE',
 $q$London. Michaelmas term lately over, and the Lord Chancellor sitting in Lincoln's Inn Hall. Implacable November weather. As much mud in the streets as if the waters had but newly retired from the face of the earth, and it would not be wonderful to meet a Megalosaurus, forty feet long or so, waddling like an elephantine lizard up Holborn Hill. Smoke lowering down from chimney-pots, making a soft black drizzle, with flakes of soot in it as big as full-grown snow-flakes -- gone into mourning, one might imagine, for the death of the sun. Dogs, undistinguishable in mire. Horses, scarcely better; splashed to their very blinkers. Foot passengers, jostling one another's umbrellas in a general infection of ill temper, and losing their foot-hold at street-corners, where tens of thousands of other foot passengers have been slipping and sliding since the day broke.$q$,
 $q$Charles Dickens, Bleak House, 1853$q$),

('PROSE',
 $q$True! -- nervous -- very, very dreadfully nervous I had been and am; but why will you say that I am mad? The disease had sharpened my senses -- not destroyed -- not dulled them. Above all was the sense of hearing acute. I heard all things in the heaven and in the earth. I heard many things in hell. How, then, am I mad? Hearken! and observe how healthily -- how calmly I can tell you the whole story. It is impossible to say how first the idea entered my brain; but once conceived, it haunted me day and night. Object there was none. Passion there was none. I loved the old man. He had never wronged me. He had never given me insult. For his gold I had no desire. I think it was his eye! yes, it was this! He had the eye of a vulture -- a pale blue eye, with a film over it. Whenever it fell upon me, my blood ran cold.$q$,
 $q$Edgar Allan Poe, The Tell-Tale Heart, 1843$q$);
