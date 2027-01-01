# Project File

A Hocal AI project is stored in a single file with the extension `.hai`. It holds your folders, your
media files and every version of each media file, so a project can be copied, moved and backed up as
one file.

!!! note "Early stage"
    You can open a project file and save a project, with or without a password, in the main window. Image files can
    be imported and are shown; other media cannot be added yet.

## What a project contains

* **Project information** - when the project was created and when it was last saved; the project has no name of its
  own, its name is the name of its file
* **Folders** - nested to any depth
* **Media files** - images and videos, placed in the project itself or in a folder
* **History** - every media file keeps its versions; the last one is the current version, the first one
  is the original. A version can have a name, and it records what produced it

## Names

The names of folders and of media files

* are 1 to 255 characters long,
* do not start or end with a space and contain no line break,
* contain none of the characters `/ \ : * ? " < > |`.

Two folders in the same place cannot share a name, and neither can two media files. Upper and lower
case make no difference here. A media name has no file extension; the extension belongs to each
version.

## Encryption

A project file can be protected with a password. It is then encrypted with AES-256-GCM, and the key is
derived from the password with PBKDF2-HMAC-SHA256.

!!! warning "A lost password cannot be recovered"
    There is no second key and no back door. Without the password the content of an encrypted project
    is lost.

Without the password, the file only reveals that it is an encrypted Hocal AI project, its file version
and its size. A wrong password, a changed byte and a cut file are all detected when the file is opened.

The application keeps media content in temporary files encrypted with a random key that exists only in
memory. The exception are the copies you drag or copy out of the application: they are temporary files
in the clear until the application is closed, see [Main window](main-window.md).

## Safety of your data

* A save writes a new file first and then replaces the old one in a single step. If saving fails, the
  previous file stays as it was.
* A damaged file, a file of a newer version and a file whose content does not match its description are
  rejected when opened.
* In a file without a password the built-in checksum finds damage, such as an incomplete copy. It does
  not protect against deliberate changes.

## Limits

| What                                | Limit     |
|-------------------------------------|-----------|
| One version of a media file         | 512 MiB   |
| One preview image                   | 1 MiB     |
| Versions of one media file          | 1,000     |
| Entries in the file (ZIP entries), preview images not counted | 100,000   |
| Description of the project tree     | 16 MiB    |
| Length of a name                    | 255 characters |

## File layout

This section is of interest if you want to read a project file with your own tools.

The file starts with a small header that is never encrypted. All numbers are big endian.

| Part                  | Size     | Content                                                        |
|-----------------------|----------|----------------------------------------------------------------|
| Magic                 | 8 bytes  | `HOCALPRJ`                                                     |
| File version          | 2 bytes  | `1`                                                            |
| Mode                  | 1 byte   | `0` plain, `1` AES-256-GCM                                     |
| Encryption parameters | 69 bytes | only if encrypted: derivation, iterations, salt, IV, block size, check value |
| Checksum              | 64 bytes | SHA-512 of everything behind the header                        |

Behind the header follows a ZIP archive, encrypted block by block if the file has a password. Because of
the header the file is not a standard ZIP file, and some ZIP tools refuse to open it.

The first entry of the archive is `manifest.yaml`. Folders and media files appear in the archive as
directories named by their id, and each version of a media file is one file in the directory of that
media file:

```text
manifest.yaml
<folder id>/
<folder id>/<media id>/
<folder id>/<media id>/<version id>.png
<folder id>/<media id>/<version id>.thumb.image
<folder id>/<media id>/<version id>.png
```

A version may be followed by a small preview, its thumbnail `<version id>.thumb.<kind>`. It is optional and not
mentioned in `manifest.yaml`; a version has at most one. The end of the name tells what kind of preview it is. The
application currently writes one kind, a preview picture, named `.thumb.image`. A thumbnail that is missing, damaged
or of an unknown kind does not keep the project from opening; one that belongs to no version, or a second one for the
same version, does.

The real names exist only in `manifest.yaml`, which describes the whole project:

```yaml
info:
  created: "2026-12-01T10:15:30Z"
  modified: "2026-12-19T08:00:00Z"
folders:
  - id: 3f2b8c1e-5a4d-4e8b-9c1a-7d6e5f4a3b2c
    name: Beach
    folders: []
    media:
      - id: 9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d
        name: Sunset
        history:
          - id: 1c2d3e4f-5a6b-4c7d-8e9f-0a1b2c3d4e5f
            extension: png
            created: "2026-12-01T10:16:00Z"
            data:
              type: original
          - id: 2d3e4f5a-6b7c-4d8e-9f0a-1b2c3d4e5f6a
            extension: png
            created: "2026-12-02T09:00:00Z"
            name: Negative
            data:
              type: filter
              filterId: negative
media: []
```

* Ids are lower case UUIDs and unique within the project.
* Times are ISO-8601 in UTC with the suffix `Z`.
* An extension has 1 to 16 lower case letters or digits, without the dot.
* A version has an optional `name`. A missing name is the same as an empty one.
* The first version of a media file, and only the first one, has the data type `original`. The data types are:

| Type       | Fields                                            | Meaning                              |
|------------|---------------------------------------------------|--------------------------------------|
| `original` | none                                              | not derived from another version     |
| `filter`   | `filterId`, optional `settings`                   | a filter produced the version        |
| `crop`     | `x`, `y`, `width`, `height` in pixels             | the version was cut out of another   |

`filterId` names the filter, and `settings` holds what it was applied with. A missing setting has its default:

| `filterId`   | Settings                                              |
|--------------|-------------------------------------------------------|
| `negative`   | none                                                  |
| `blackWhite` | `threshold` (number from 0 to 1, default 0.5)         |
|              | `inverted` (`true` or `false`, default `false`)       |
|              | `light` (colour `#RRGGBB`, default `#FFFFFF`)         |
|              | `dark` (colour `#RRGGBB`, default `#000000`)          |
| `grayscale`  | `red`, `green`, `blue` (weights from 0 to 1, each     |
|              | default 0.5)                                          |

A version of a later data type or filter cannot be read by an application that does not know it; the file is then
rejected when opened.
