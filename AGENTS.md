# Checks

Run `./gradlew check --continue` before opening a pull request. Local `agent-check` runs comment hygiene automatically when installed on `PATH`.

| Mistake | Enforced by | The message points at |
| --- | --- | --- |
| Commented-out code | `agent-check comments --all-banners` on `./gradlew check --continue` | Delete it. Do not turn it back into live code |
| A banner or divider comment | `agent-check comments --all-banners` | Delete the divider |
| A `TODO`, `FIXME`, `HACK`, `XXX`, or `workaround` comment | `agent-check comments --all-banners` on `./gradlew check --continue` | Fix the root cause or delete the stale comment |
