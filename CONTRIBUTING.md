# Contributing

Thank you for your interest in the EvoAl benchmark suites. This repository on GitHub is a public copy:
the development takes place in a GitLab project of the EvoAl team, which copies its branches
`develop` and `release` and its tags here.

## Issues

Report bugs, questions and ideas as GitHub issues. Please name the EvoAl version, the plugin (COCO or
CEC 2013 LSGO), what you ran (configuration, command line) and what happened, with the log if there is
one. A maintainer answers on GitHub and plans the work in the internal project. The issue is linked to
it and closed here when the change is on `develop` of this copy.

The issue and merge request numbers in the commit messages (e.g. `#7`, `!9`) are those of the internal
project, not of GitHub.

## Pull requests

Pull requests are welcome, but they are not merged on GitHub, because the copy is overwritten by the
internal project. A maintainer applies the changes of a pull request there, with you as their author,
and closes the pull request with a link to the commit when it reaches this copy.

- Base the pull request on `develop`.
- Keep it to one change, with a short description of what it changes and why.
- Run the tests before: `mvn -f src/pom.xml verify` (see "How to build" in the README).
- Follow the style of the code around your change.

By contributing, you agree that your contribution is licensed under the Apache License 2.0, the
licence of this repository (see `LICENSE.md`).

## Releases

The benchmark suites are released together with EvoAl, with the same version (e.g. `2027.4.0`). The
releases on GitHub hold the plugins as an archive for an EvoAl installation (see "Releases" in the
README).
