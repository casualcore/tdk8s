# Contributing

Pull requests are welcome, preferably against `develop`.

Ensure you follow guidelines detail in [development guidelines](#development-guidelines)

Assign the PR to the [listed maintainers](MAINTAINERS.md).

## Development Guidelines

The following describes some guidelines for development with `tdk8s`.

Follow these guidelines when adding new features of making changes.

### Static Analysis

Always run sonar on all changes prior to PR.

Ensure the follow is true for the changes made:
* No issues are added / left unresolved.
* Test coverage has not reduced.
* Code duplicate has not increased.

### Code Style

Code style is enforced using the `spotless` plugin.

https://github.com/diffplug/spotless

The style settings are therefore enforced during gradle `check` stage.

To import these code style settings into you IDE import the settings:

[eclipse format](spotless-checkstyle.xml)
[intellij format](java_groovy_code_style.xml)

### Copyright Notice

All files must use the following copyright notice template:

```text
Copyright (c) $originalComment.match("Copyright \(c\) (\d+)", 1, " - ", "$today.year")$today.year, The casual project. All rights reserved.

This software is licensed under the MIT license, https://opensource.org/licenses/MIT
```

### Intellij

Recommended settings for intellij:

`Settings -> Tools -> Actions on Save`
- Update copyright notice
- Optimise imports