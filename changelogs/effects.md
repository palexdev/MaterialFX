## 25.3.0 - 09/12/2026 - 6f921fca

### Features

- [`7468938e`](https://github.com/palexdev/MaterialFX/commit/7468938e) NumberUtils: add lerp

### Bug Fixes

- [`0835d7e9`](https://github.com/palexdev/MaterialFX/commit/0835d7e9) MFXBackdrop: size to the owner as soon as it is shown



## 25.2.0 - 30/11/2026 - 300cf31b

### Removed

- [`6d4a9e76`](https://github.com/palexdev/MaterialFX/commit/6d4a9e76) Deprecate TransitionPane for removal

### Refactoring

- [`918c1e2c`](https://github.com/palexdev/MaterialFX/commit/918c1e2c) MFXSurface: improve shadow handling



## 24.2.1 - 07-09-2025 - eb8aea6d

### Refactoring

- <6bbbab23> Revert 0165e785 and set ripple color at every generation



## 24.2.0 - 31-07-2025 - 10f296ba

### Features

- <8024a5bd> Backport changes to SizeProperty and PositionProperty from MFXCore (again)
- <6e91502c> Backport changes to SizeProperty and PositionProperty from MFXCore, remove Styleable versions



## 24.1.0 - 03-07-2025 - cc69b56a

### Features

- <e7fcfdd6> Introduce MFXBackdrop as the replacement for MFXScrimEffect
- <b88d25c2> Reviewed Size, Position and relative properties, as well as adding units support for StyleableSizeProperty and StyleablePositionProperty
- <b72d4c4a> Animations: add a few extra convenience methods to the AbstractBuilder
- <9c093f6a> Add Material Expressive motion curves

### Refactoring

- <1a8f68b7> AnimationFactory: generify factory by returning the array of KeyFrames rather than the Timeline, while keeping the convenience of build(...)
- <2629a82a> RippleGenerator: do not generate if Position is null
- <0165e785> Bind ripple color rather than set and update later. Useful for controls such as toggles which change their background according to the selection state
- <e5d8dc0e> ElevationLevel: LEVEL0 does not indicate null anymore, use NONE instead. Make animate() static
- <73c90be6> M3Motion: fix misspell

### Documentation

- <4995b7b7> Fix Javadoc error