# Contributing

Contributions are most welcome, preferably as pull requests against `develop`.

Feel free to develop anyway you like, though please follow the guidelines detailed
below to assist you with developing a successful contribution.

## Contents

* [tdk8s Developer Experience (DX)](#tdk8s-developer-experience-dx)
* [Codebase Overview](#codebase-overview)
* [Getting Started](#getting-started)
* [Reporting Bugs and Requesting Features](#reporting-bugs-and-requesting-features)
* [Pull Request Workflow](#pull-request-workflow)
* [Development Guidelines](#development-guidelines)
  * [Testing and Integration Tests](#testing-and-integration-tests)
  * [Static Analysis](#static-analysis)
  * [Code Style](#code-style)
  * [Documentation and Javadoc](#documentation-and-javadoc)
  * [Copyright Notice](#copyright-notice)
    * [IntelliJ IDEA](#intellij-idea)
* [Community and License](#community-and-license)

## tdk8s Developer Experience (DX)

`tdk8s` is designed to simplify the developer experience when writing, running and debugging tests against `k8s`.
Everything in the codebase should stay focused on reducing the developer's workload, so they can concentrate on testing
their software rather than wrestling with `k8s` plumbing or [`fabric8`](https://github.com/fabric8io/kubernetes-client) boilerplate.

When designing new features or modifying existing code, keep the following principles in mind:
* Keep the API simple and readable, using sensible defaults and resource aliases so common test scenarios require minimal code.
* Hide `k8s` and `fabric8` client complexity where possible, whilst still allowing developers to drop down to `fabric8` resources or `KubernetesClient` when more control is needed.
* Ensure tests work seamlessly whether run locally from a developer's IDE or within a CI/CD pipeline, without needing modifications to the test code (for example, transparent `port-forward` fallback).
* Prefer deterministic behaviour (such as readiness checks, probes and waiting for deletion) over arbitrary sleeps or retries, and fail fast with clear exceptions when inputs are invalid.

Always look at changes from the perspective of a developer writing tests with `tdk8s`. If a feature feels verbose,
inconsistent or awkward to use in a test, take the time to simplify the API before raising a PR.

## Codebase Overview

The repository is structured as a multi-module [Gradle](https://gradle.org/) project:

| Module | Purpose |
| --- | --- |
| `test-kube` | Core `tdk8s` library (`src/main/java`), unit tests (`src/test/groovy`), and live `k8s` integration tests (`src/integration/groovy`). |
| `test-kube-samples` | Reusable sample `fabric8` resource definitions (`NginxResources`, `AlpineResources`, `WildflyResources`) shared by unit/integration tests and documentation examples. |

Within `test-kube` (`se.laz.casual.test.tdk8s`), code is organised by responsibility:

| Package | Responsibility |
| --- | --- |
| `tdk8s` | Public entry point `TestKube` (managed resource registration, `init`/`destroy`, `getConnection`, access to `ResourcesStore` and `KubeController`). |
| `tdk8s.controller` | `KubeController` facade (with input validation in `ControllerParameterValidator`) delegating to specialised controllers. |
| `tdk8s.controller.provisioning` | Creating/deleting managed resources (`Pod`, `Deployment`, `Service`, `ConfigMap`), sync/async provisioning and destruction, `Deployment` scaling, `ProvisioningProbe` execution, and alias lookup (`ResourceLookupController`). |
| `tdk8s.controller.connection` | Establishing `Service` and `port-forward` connections and checking network access. |
| `tdk8s.controller.exec` | Synchronous and asynchronous command execution inside pods. |
| `tdk8s.controller.logging` | Fetching full, tailed, or time-filtered pod logs. |
| `tdk8s.controller.transfer` | Uploading and downloading files to/from pods. |
| `tdk8s.store` | `ResourcesStore` and per-resource stores (`PodStore`, `DeploymentStore`, `DeploymentPodsStore`, `ServiceStore`, `ConfigMapStore`, `ProvisioningProbeStore`) mapping aliases to managed resources. |
| `tdk8s.resources` | Stateless helper utilities for adapting `fabric8` resource definitions before provisioning (`ImageUpdater`, `EnvironmentUpdater`, `VolumeMounter`, `FileMount`, `ConfigMapFactory`, `ContainerFinder`). |
| `tdk8s.watchers` | Kubernetes watch utilities (`DeleteWatcher`, `DeleteResourceWatcher`) used to confirm deterministic resource cleanup. |

## Getting Started

Prerequisites:
* **JDK 21** — the build targets Java 21 via Gradle toolchains ([OpenJDK](https://openjdk.org/)). Compiler warnings are treated as errors (`-Xlint:all -Werror`).
* **Kubernetes cluster** (for integration tests) — any `k8s` compatible cluster accessible via [`kubectl`](https://kubernetes.io/docs/tasks/tools/) (e.g. [`k3s`](https://k3s.io/), [`minikube`](https://minikube.sigs.k8s.io/), or [`KinD`](https://kind.sigs.k8s.io/)), with access to pull test images (`nginx`, `alpine`, `wildfly`).

Useful Gradle commands (using the included wrapper):

```shell
# Run unit tests, Spotless formatting checks, and SpotBugs
./gradlew check

# Run unit tests only
./gradlew test

# Run a single unit test class
./gradlew :test-kube:test --tests "se.laz.casual.test.tdk8s.resources.EnvironmentUpdaterTest"

# Auto-format Java sources with Spotless
./gradlew spotlessApply

# Run live Kubernetes integration tests
./gradlew intTest

# Rerun live Kubernetes integration tests
./gradlew intTest --rerun
```

## Reporting Bugs and Requesting Features

Use GitHub Issues to report bugs or propose new features.

When reporting a bug, please include:
* The `tdk8s` version, JDK version, and `k8s` flavour/version.
* Steps to reproduce (or a minimal test case).
* Relevant logs, stack traces, and expected vs actual behaviour.

For larger features or changes that affect the public API, please open an issue to discuss the design before investing time in implementation.

## Pull Request Workflow

1. Fork the repository and create a branch from `develop`.
2. Keep pull requests focused on a single bug fix or feature.
3. Link any relevant issues in the PR description and summarise what changed and why.
4. Before raising the PR, confirm:
   * `./gradlew check` passes with no warnings, formatting violations, or SpotBugs issues.
   * `./gradlew intTest` passes against a `k8s` cluster.
   * Static analysis (Sonar) checks are clean.
   * Javadoc and [README.md](README.md) are updated where applicable.
   * All new files include the copyright header.

### Testing

All unit and integration tests must pass prior to PR.

* Unit tests should be written using [Spock](https://spockframework.org/). All new logic, edge cases, and error handling must have unit test coverage.
  * Unit tests must be fast and not require a `k8s` cluster to run.
  * Run using `./gradlew test`.
* Integration tests are required for all new features.
  * Use `tdk8s` itself to provision, exercise, and tear down real `k8s` resources.
  * Run `./gradlew intTest` against a `k8s` cluster (e.g. [`k3s`](https://k3s.io/), [`minikube`](https://minikube.sigs.k8s.io/), [`KinD`](https://kind.sigs.k8s.io/), etc.) to verify your changes end-to-end before opening a PR.
  * Writing an integration test:
    * verifies real cluster behaviour that mocks cannot catch,
    * doubles as working documentation for users,
    * directly validates that the developer experience of your new feature feels clean and ergonomic in practice.

### Static Analysis

[SpotBugs](https://spotbugs.github.io/) runs automatically as part of `./gradlew check` (reports are written under `build/reports/`).

Always run [SonarQube](https://www.sonarsource.com/products/sonarqube/) on all changes prior to PR (configured by default to target a local instance at `http://localhost:9000` in [build.gradle](build.gradle)):

```shell
./gradlew check sonar -Dsonar.token=<your-token>
```

Ensure the following is true for the changes made:
* No issues are added / left unresolved.
* Test coverage has not reduced.
* Code duplication has not increased.

If you do not have a local SonarQube instance available, note this in your PR so a maintainer can verify it during review.

### Code Style

Code style is enforced using the [`spotless`](https://github.com/diffplug/spotless) plugin during the Gradle `check` stage.

You can automatically format Java source files using:

```shell
./gradlew spotlessApply
```

To import these code style settings into your IDE, import the settings:
* [eclipse format](spotless-checkstyle.xml)
* [intellij format](java_groovy_code_style.xml)

### Documentation and Javadoc

* Public classes and methods should have clear Javadoc comments (built during `./gradlew javadoc`).
* When adding or changing user-facing functionality or helpers, update [README.md](README.md) with accurate usage examples.

### Copyright Notice

All source files must include the MIT copyright header at the top of the file:

```text
/*
 * Copyright (c) 2026, The casual project. All rights reserved.
 *
 * This software is licensed under the MIT license, https://opensource.org/licenses/MIT
 */
```

For files edited across multiple years, use a year range (e.g. `2025 - 2026`).

#### IntelliJ IDEA

Recommended settings for [IntelliJ IDEA](https://www.jetbrains.com/idea/):

* `Settings -> Editor -> Copyright -> Copyright Profiles` — add a profile with the following Velocity template to keep copyright years updated automatically:

```text
Copyright (c) $originalComment.match("Copyright \(c\) (\d+)", 1, " - ", "$today.year")$today.year, The casual project. All rights reserved.

This software is licensed under the MIT license, https://opensource.org/licenses/MIT
```

* `Settings -> Tools -> Actions on Save`:
  * Update copyright notice
  * Optimise imports

## Community and License

Please keep discussions in issues and pull requests constructive and respectful.

By contributing to `tdk8s`, you agree that your contributions will be licensed under the [MIT License](LICENSE).
