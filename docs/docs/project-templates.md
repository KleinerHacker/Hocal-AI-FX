# Project Templates

A project template says which folders a new project starts with. The page **New** of the **File** tab offers one entry
per template. Hocal AI brings two templates along, and you can add your own.

| Template                     | Folders              |
|------------------------------|----------------------|
| **Empty project**            | none                 |
| **Structured by media type** | **Images**, **Videos** |

## Your own templates

Each template is one YAML file with the extension `.yaml` or `.yml` in the folder `.hocal-ai/templates` of your home
directory:

| System         | Folder                                       |
|----------------|----------------------------------------------|
| Windows        | `C:\Users\<your name>\.hocal-ai\templates`   |
| Linux, macOS   | `~/.hocal-ai/templates`                      |

Hocal AI creates the folder when it starts. It reads the files again every time you open the **File** tab, so a new or
changed file shows up without a restart. Your templates are listed behind the built-in ones, in the order of their file
names; sub folders are not read.

### Example

```yaml
name: Short film
description: Folders for the material of a short film.
folders:
  - name: Storyboard
  - name: Scenes
    folders:
      - name: Drafts
      - name: Final
  - name: Sound
```

### Translations

A template can carry its texts in more than one language. The block `translations` is optional; where a text has no
translation for the language of the application, the text of the file itself is used. The application knows English
(`en`) and German (`de`).

```yaml
name: Short film
description: Folders for the material of a short film.
translations:
  de:
    name: Kurzfilm
    description: Ordner für das Material eines Kurzfilms.
folders:
  - name: Scenes
    translations:
      de: Szenen
```

The folders of a new project are named in the language the application has when the project is created; they are not
renamed afterwards.

### Keys

| Key            | Where                | Required | Meaning                                                          |
|----------------|----------------------|----------|------------------------------------------------------------------|
| `name`         | template             | yes      | Name shown on the page **New**                                   |
| `description`  | template             | no       | Text below the name                                              |
| `translations` | template             | no       | Per language code: `name` and `description`, each optional       |
| `folders`      | template, folder     | no       | List of the folders inside, in their order, nested to any depth  |
| `name`         | folder               | yes      | Name of the folder                                               |
| `translations` | folder               | no       | Per language code: the name of the folder                        |

Keys that are not listed here are ignored. Every value is a text; put a name that looks like a number or like `true` in
quotes, for example `name: "2027"`.

The names of the folders follow the rules of a [project file](project-file.md#names): 1 to 255 characters, no space at
the start or the end, no line break and none of the characters `/ \ : * ? " < > |`. Two folders in the same place cannot
share a name, in any language; upper and lower case make no difference.

The exact structure is described by the JSON Schema
[`project-template.schema.json`](https://github.com/KleinerHacker/Hocal-AI-FX/blob/master/app/ui/src/main/resources/org/pcsoft/app/hocal/app/data/project-template.schema.json),
which many editors can use to check a file while you write it.

### A file that cannot be used

A file that is not valid YAML, has no name, holds a value of the wrong kind or a folder name that breaks the rules above
is left out as a whole. The application starts and offers the other templates; the reason is written into the log as a
warning that names the file.

Your templates show a common icon of their own.
