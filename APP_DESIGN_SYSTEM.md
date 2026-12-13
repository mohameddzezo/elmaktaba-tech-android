# Mobile App Design System — 0.7.0

## Direction
Premium Tech: a native-feeling mobile storefront with a deep black foundation, layered charcoal surfaces, crisp white typography, and confident gold highlights. The app uses the same brand family as Elmaktaba Tech while keeping its own mobile layout and interaction patterns rather than imitating the website.

## Color tokens
- App background: `#090909`
- Main card surface: `#141414`
- Secondary surface: `#1F1F1F`
- Main text: `#F8F8F8`
- Secondary text: `#A8A8A8`
- Brand gold / primary action: `#F5C518`
- Selected gold surface: `#30270D`
- Borders: `#353535`

The official logo remains unchanged. Gold is used for focus, prices, selected navigation and primary actions, not as a large background everywhere.

## UI principles
- Use black as the page canvas, with distinct charcoal cards and image wells.
- Preserve product image proportions in product cards; avoid aggressive crops that cut off bands, straps or packaging.
- Give product names strong contrast and prices a clear gold treatment.
- Keep category and product cards consistent, generously spaced and easy to tap.
- Keep bottom navigation on a dark surface with a restrained gold selected state.
- Preserve Arabic RTL layout and accessible contrast.

## Motion system
- Page navigation: fade + short horizontal movement + subtle scale, 280 ms.
- Back navigation: reverse movement and fade, 240 ms.
- Product list entrances: staggered fade + rise + subtle scale, 280 ms with capped stagger.
- Tappable surfaces: small press-in scale on touch-down and smooth return on release.
- Bottom navigation: short spring-like scale response when the selected tab changes.
- Favorite action: brief heart pulse.
- No continuous or distracting looping animations.

## Product-detail experience
- Display every product image exposed by the Store API in a swipeable gallery with selectable thumbnails.
- Show rating, review count, SKU, sale pricing and purchasability only when supplied by the API.
- Preserve formatted product description HTML instead of flattening all content into plain text.

## Product scope note
This is a visual-system and interaction-feedback update. Existing Store API data, product navigation, local favorites, and current website checkout handoff remain as implemented. It does not add a native cart, login, or checkout flow.


## Interactive 3D prototype
- The KOSPET TANK T4 detail page includes a procedural 3D watch viewer.
- Drag rotates the watch; pinch gestures zoom. Idle auto-rotation stops on touch and pauses when the WebView detaches.
- This is an approximate concept model built from public dimensions and reference imagery, not official CAD.
- Three.js 0.187.0 is loaded from jsDelivr at runtime; network access and WebGL support are required.
