# Drupal project maintainer toolkit

## Task

- Create a PHPStorm IDE plugin using the template from https://github.com/JetBrains/intellij-platform-plugin-template
- We need to follow the instructions from https://plugins.jetbrains.com/docs/intellij/developing-plugins.html
- We are using these JetBrains plugins for the plugin development:
  - https://plugins.jetbrains.com/plugin/22851-plugin-devkit
  - https://plugins.jetbrains.com/plugin/7282-liveplugin
- We should publish this plugin on https://plugins.jetbrains.com


## Plugin description

This plugin will help Drupal project maintainers with their everyday tasks.

Here is an example of such a project: https://www.drupal.org/project/examples.

### Terminology

When we say "project", we mean the Drupal project.
When we say "D.O." we mean Drupal.org.
Here are the basic terminology about Drupal maintainers: https://www.drupal.org/docs/develop/managing-a-drupalorg-theme-module-or-distribution-project/maintainership/offering-to-become-a-project-owner-maintainer-or-co-maintainer/terminology

### Basic features

- Each of the plugin capabilities should work independently of each other if possible.
- For each of the plugin capabilities we should be able to toggle on/off on the plugin UI.
- The plugin settings should export the configuration as a JSON file.
- For real project testing on API urls and tokens we should use this: https://www.drupal.org/project/examples.

## Plugin capabilities

- Identity which Drupal project (contrib) is the current folder or opened file
	- machine name
	- version
	- git.drupalcode.org equivalent URL

- For the project identified provide some basic statistics and info
	- Usage (installations)
	- Versions supported
	- Latest version
	- Maintainers list
	- Issues stats
	- In fact, we need to display everything we have on the right sidebar of the project page on D.O.

- Issues features
	- Get data from D.O. issues for this project (all, with filters, with patches etc)
	- Find, apply, test patches from an Issue
	- Create a local ddev instance for an Issue

- Working with the code
	- Ability to connect with git.drupalcode.org and use the API using a GitLab key
	- Run gitlab CI tests locally
	- Setup, installation and usage of cli tools for code (drush, phpstan, phpunit, phpcs, phpcbf, git hooks, drupalorg)

- Help for new maintainers
	- Onboarding for how to use the plugin
	- Help me setup my IDE
	- Drupal project terminology explained (texts, images)
	- Onboarding for how to manage the project on Drupal.org
	- Help with attribution on code PRs
	- Help me to apply a patch
	- Help me use related (cli) tools (e.g. drupalorg cli)
	- Suggest cli tools that could be installed to help with project maintenance
	- Suggest other PHPStorm IDE plugins to help the maintainer
  - Drupal development tips (small and usefully)

- Validations
	- Validate the project structure
	- Validate README
	- Validate composer.json
	- Validate basic files like `*info.yml`
	- Validate testing files
	- Validate git commits (from a conventional commits pattern)

- Testing
	- Create testing files and testing config (phpunit, behat, cypress, nightwatch)
	- cspell
	- phpstan
	- multiple PHP versions testing
	- multiple Drupal core versions

- Security
	- Run security audits (composer, AI agent)
	- Suggest security optimizations

- AI assistant (integration with the official JetBrains plugin: https://plugins.jetbrains.com/plugin/22282-jetbrains-ai-assistant)
	- Chat with my project
	- Explain this project to me
	- Do VCS-related tasks (blame, switch branches, merge, commit cherry-pick, new tag, git commit with attribution, etc)
	- Summarize an issue
	- Summarize what changed since a datetime
		- git logs
		- issues closed
		- issues opened
	- Generate RELEASE notes from git logs
	- Suggest names for new releases
	- Generate issue templates
	- Generate logo.png
	- Generate AI md files (AGENTS.md, Skills, CLAUDE.md etc)
	- Generate AI tools to help maintain exactly this module (mcp, custom commands, etc)

## How to work

- The plugin should be able to work on static code. No Drupal instance running should be required.
- Split the plan into smaller features so we can work in smaller batches everytime
- Each feature implemented should include functional testing
- We prioritize these programming languages to write the plugin code:
	- Kotlin
	- Typescript
	- Javascript
	- Bash

## Appendix

### Basic tools for Drupal development

- git
- composer
- PHP
- ddev
- https://www.drupal.org/project/coder
- phpstan
- phpcs, phpcbf
- phpunit

### D.O. API

We should use many of the API features for the plugin.

- RESTful Web Services: https://www.drupal.org/drupalorg/docs/apis/rest-and-other-apis (see also https://git.drupalcode.org/project/restws)
- Update status XML: https://www.drupal.org/drupalorg/docs/apis/update-status-xml
- D.O. API docs: https://api.drupal.org/api/drupal

### Tools for interacting with Drupal.org API

- https://github.com/mglaman/drupalorg-cli
- https://www.npmjs.com/package/drupal-api-client
- https://github.com/EclipseGc/drupal-org-api
- https://github.com/hussainweb/drupal-api-client

### Other tools for Drupal development

#### D.O. helper modules

- https://www.drupal.org/project/coder
- https://www.drupal.org/project/devel
- https://www.drupal.org/project/dtt
- https://www.drupal.org/project/automated_testing_kit

#### cli tools for GitLab

- glab (https://docs.gitlab.com/cli)


#### UAT and sandboxes

- tugboat: https://www.drupal.org/docs/develop/git/using-git-to-contribute-to-drupal/using-tugboat-previews-on-drupal-core-and-contrib-merge-requests
- https://www.drupal.org/project/DrupalPod

#### ddev plugins

- https://github.com/ddev/ddev-drupal-contrib
- https://github.com/justafish/ddev-drupal-core-dev

#### linting

- https://www.npmjs.com/package/eslint-plugin-drupal-contrib
- https://www.npmjs.com/package/eslint-config-drupal-bundle


#### Composer plugins and packages

- https://github.com/joachim-n/drupal-core-development-project
- https://github.com/cweagans/composer-patches
- https://github.com/mglaman/composer-drupal-lenient

#### Release management

- https://drupal-mrn.dev

### How to get data from D.O. using an API


### D.O. project structure

- https://www.drupal.org/docs/develop/creating-modules/basic-module-building-tutorial-lorem-ipsum-generator/basic-structure
- https://drupalize.me/tutorial/concept-anatomy-module
- https://drupalbook.org/docs/8/creating-custom-modules/basic-structure
- https://www.drupal.org/docs/develop/creating-modules/let-drupal-know-about-your-module-with-an-infoyml-file

Notice that not all files mentioned on the docs above are required.

### Additional files for better maintenance

- `.gitlab-ci.yml` for GitLab CI similar to https://git.drupalcode.org/project/webform_yuboto/-/blob/1.0.x/.gitlab-ci.yml.
See related docs on https://www.drupal.org/node/3356364
- `.cspell-project-words.txt` (if needed, to add exceptions for cspell)
- There should be no LICENSE file on root. Drupal injects this file automatically while packaging.

### README.md best practices

- README.md (on root) that should contain only these sections (do not include the parenthesis content):
	- About
	- Basic usage
	- Basic Services (if any)
	- Extend and override
	- Security notices (if any)
- README.md content should be written for experienced Drupal developers.
- Do not add the file structure on README.md
- No dummy instructions like `How to install` should be added to README.md.
- All the files added should follow the Drupal coding standards (https://project.pages.drupalcode.org/coding_standards)

### License

We need to decide what license we should use for this plugin.
Drupal uses GPL-2.0-or-later. So should we use the same here?
