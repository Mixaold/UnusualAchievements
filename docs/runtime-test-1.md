# Runtime test 1 — Unusual Achievements (mod id `unusualachievements`)

Tested branch `multiversion`, HEAD `92a8ecb` (port + review-1 done, dist jars built). Rig:
`E:\Prochee\Coding\MINECRAFT - TestRig\rig.ps1`. No mod source was changed during this session.
No emulator (ryujinx/yuzu/suyu/sudachi/citron/eden/cemu/dolphin/torzu) was ever running during
any rig run; checked before every call.

## Task 1 — base scenario matrix (`scenarios\unusualachievements.json`, join mode)

13/13 PASS. No scenario changes were needed (it already passed cleanly on the 26.2 baseline
jar per `reference-26.2.md`, and it passed unmodified on every ported jar too).

| MC version | Jar | Verdict | Checks | Results folder |
|---|---|---|---|---|
| 1.21 | `1.21-1.21.1` | PASS | 37/37 | `results\1.21\unusualachievements\20260927-155226-595\` |
| 1.21.1 | `1.21-1.21.1` | PASS | 37/37 | `results\1.21.1\unusualachievements\20260927-155334-576\` |
| 1.21.2 | `1.21.2-1.21.3` | PASS | 37/37 | `results\1.21.2\unusualachievements\20260927-155438-268\` |
| 1.21.3 | `1.21.2-1.21.3` | PASS | 37/37 | `results\1.21.3\unusualachievements\20260927-155541-229\` |
| 1.21.4 | `1.21.4` | PASS | 37/37 | `results\1.21.4\unusualachievements\20260927-155648-270\` |
| 1.21.5 | `1.21.5` | PASS | 37/37 | `results\1.21.5\unusualachievements\20260927-155754-713\` |
| 1.21.6 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.6\unusualachievements\20260927-155859-541\` |
| 1.21.7 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.7\unusualachievements\20260927-160001-677\` |
| 1.21.8 | `1.21.6-1.21.8` | PASS | 37/37 | `results\1.21.8\unusualachievements\20260927-160103-805\` |
| 1.21.9 | `1.21.9-1.21.10` | PASS | 37/37 | `results\1.21.9\unusualachievements\20260927-160206-651\` |
| 1.21.10 | `1.21.9-1.21.10` | PASS | 37/37 | `results\1.21.10\unusualachievements\20260927-160309-771\` |
| 1.21.11 | `1.21.11` | PASS | 37/37 | `results\1.21.11\unusualachievements\20260927-160413-110\` |
| 26.2 | `26.2` (ported) | PASS | 37/37 | `results\26.2\unusualachievements\20260927-160516-200\` |

No mod-side failures found in task 1. All results are in
`E:\Prochee\Coding\MINECRAFT - TestRig\results\` (relative paths above are relative to that root).

(Sections for tasks 2-4 follow as they complete.)
