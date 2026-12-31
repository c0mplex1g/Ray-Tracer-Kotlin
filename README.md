# Kotlin ray tracer

A ray tracer written in Kotlin, ported from the C++ code in the *Ray Tracing in One Weekend* series by Peter Shirley, Trevor David Black and Steve Hollasch.

## Features

- Spheres (stationary and moving), quads and boxes
- Lambertian, metal, dielectric, isotropic and diffuse light materials
- Solid color, image and Perlin noise textures
- Bounding volume hierarchy (BVH)
- Instance translation and rotation about the Y axis
- Constant-density volumes (smoke and fog)
- Positionable camera with antialiasing and defocus blur

## Renders

### Bouncing balls
![Bouncing balls](images/image_bouncing_balls.png)

### Diffuse lights
![Diffuse lights](images/image_diffuse_lights.png)

### Cornell box
![Cornell box](images/image_cornell_box.png)

### Cornell box with smoke
![Cornell box with smoke](images/image_cornell_smoke.png)

### Final scene, part 1
![Final scene, part 1](images/image_final_part1.png)

### Final scene, part 2
![Final scene, part 2](images/image_final_part2.png)

## Running

Open the project in IntelliJ IDEA, choose a scene in `main()` and run it. For example:

```kotlin
fun main() {
    cornellBox()
}
```

The renderer writes a PPM image. The image texture scene also needs `earthmap.jpg`.

High sample counts can take hours. Lower the image width, samples per pixel and max depth for previews.

## Converting PPM to PNG

GitHub does not display PPM files. With [ImageMagick](https://imagemagick.org) installed, run this from the folder containing the renders (macOS or Linux):

```bash
mkdir -p images
for f in image_*.ppm; do
    magick "$f" "images/${f%.ppm}.png"
done
```

On ImageMagick 6, use `convert` instead of `magick`.