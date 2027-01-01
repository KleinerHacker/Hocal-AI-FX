# Image Filters

A filter of the [image editor](image-editor.md) computes a new image from all of its pixels. Every filter is shown here
with what it makes of this sample image:

![The sample image: mountains, a lake, a house and the sun](assets/images/filters/original.png)

## Using a filter

Open the tab **Filters** of the image editor, open the group **Color Filters** and click the button of a filter. Its
window opens over the editor:

```text
+------------------------------------------------------+
| Black and White - Hocal AI                        X  |
+------------------------------------------------------+
|                                | Threshold           |
|                                | ----o------- 0.50   |
|           preview              | [ ] Invert          |
|                                | Light colour [    ] |
|                                | Dark colour  [    ] |
|------------------------------------------------------|
|                                  [Apply]  [Cancel]   |
+------------------------------------------------------+
```

The preview on the left is a small copy of the image; the settings of the filter are on the right. A change of a setting
changes the preview only, the image itself stays as it is. **Apply** (or Enter) applies the filter with these settings to
the image and stores the result as a new version. **Cancel** (or Escape) closes the window without any change.

## Negative

Inverts the colours: every colour channel becomes its opposite, transparency stays. The filter has no settings.

![The sample image as a negative](assets/images/filters/negative.png)

## Black and White

Turns the image into two colours. For every pixel the mean of red, green and blue is taken, from 0 (black) to 1 (white).
A pixel whose mean is above the threshold becomes the light colour, every other pixel the dark colour, also one whose
mean equals the threshold. Transparency stays.

| Setting          | Meaning                                                          | Default |
|------------------|------------------------------------------------------------------|---------|
| **Threshold**    | The limit between dark and light, from 0 to 1                    | 0.50    |
| **Invert**       | Swaps the two colours: bright areas become dark and vice versa   | off     |
| **Light colour** | The colour of the pixels above the threshold                     | white   |
| **Dark colour**  | The colour of all other pixels                                   | black   |

![The sample image in black and white with the default settings](assets/images/filters/blackWhite.png)

## Grayscale

Turns the image into shades of grey. Every pixel gets the weighted mean of its red, green and blue, so a channel with a
larger weight counts more: with a large weight of red, red areas become lighter. Only the ratio of the weights matters,
so 0.2, 0.2, 0.2 gives the same picture as 1, 1, 1. With all weights 0 the image becomes black. Transparency stays.

| Setting             | Meaning                                  | Default |
|---------------------|------------------------------------------|---------|
| **Weight of red**   | How much red counts, from 0 to 1         | 0.50    |
| **Weight of green** | How much green counts, from 0 to 1       | 0.50    |
| **Weight of blue**  | How much blue counts, from 0 to 1        | 0.50    |

![The sample image in shades of grey with the default settings](assets/images/filters/grayscale.png)
