# LapTopHub — Frontend Architecture & Implementation Blueprint

**Version:** 1.0 (proposed engineering baseline)  
**Scope:** Version 1 customer storefront, administration and proposed delivery staff interface  
**Status:** Ready for review; not an implementation or a verified backend API contract.

## 1. Product constraints and design principles

- Responsive desktop, tablet and mobile layouts; professional, minimal, consistent visual language.
- Reusable components; skeletons, empty states, retryable errors and accessible forms.
- No production prices, stock, delivery fees, secrets or credentials hardcoded in frontend code.
- No discounts, coupons, online payment or guest cart in V1. Browsing and comparison may be public; adding to cart requires authentication.
- Phone verification must succeed before checkout. COD only; district-based delivery fees are configured by admin and calculated by backend. Displayed product price includes applicable taxes.
- Expired unconfirmed orders are cancelled and stock released by backend. Confirmed orders retain reservations until shipment or cancellation; physical stock is deducted at shipment. Track individual laptop serial numbers before shipment.
- Three failed delivery attempts trigger return-to-store and inspection. Eligible partial laptop returns are supported. Original delivery fees are refundable for eligible full seller-fault returns, subject to applicable rights.
- Admin password authentication initially; MFA required before public release. SMS/email providers are selected during implementation. The UI must not expose provider secrets.
- Prior project summary suggests Sri Lanka, LKR, React, Spring Boot and PostgreSQL. Confirm exact role names, return window, status enums and endpoints against the approved requirements before integration.

## 2. Design system (approved palette)

| Token | Value | Usage |
|---|---|---|
| primary | `#2563EB` | Main actions, links, focus indicators |
| navy | `#0F172A` | Text, header, admin sidebar |
| background | `#F8FAFC` | Page background |
| surface | `#FFFFFF` | Cards, forms, dialogs |
| success | `#16A34A` | Success indicators and icons |
| error | `#DC2626` | Errors and destructive actions |

Supporting neutral tokens: muted text `#475569`, border `#CBD5E1`, warning text `#92400E`, warning background `#FFFBEB`, success text `#166534`. These are proposed extensions, not replacements for your palette. Do not use white small text on the success green without checking contrast; use dark success text on a pale background. Use dark navy on light surfaces, white on primary buttons, and text/icons as well as color for statuses. Target WCAG 2.2 AA (4.5:1 normal text, 3:1 large text and applicable UI graphics). Verify all actual component states with contrast tests.

```css
:root {
  --color-primary: #2563EB;
  --color-navy: #0F172A;
  --color-background: #F8FAFC;
  --color-surface: #FFFFFF;
  --color-success: #16A34A;
  --color-error: #DC2626;
  --color-muted: #475569;
  --color-border: #CBD5E1;
  --color-warning-text: #92400E;
  --color-warning-bg: #FFFBEB;
  --color-success-text: #166534;
  --radius-control: 8px;
  --radius-card: 12px;
  --font-sans: Inter, system-ui, sans-serif;
}
```

Typography: Inter; body 16px, labels 14px, captions 12–14px, H1 32–48px responsive, H2 24–32px, H3 18–24px. Use a 4px spacing base (4, 8, 12, 16, 24, 32, 48, 64). Content max width 1280px; horizontal padding 16px mobile, 24px tablet, 32px desktop. Breakpoints proposed: 640, 768, 1024, 1280, 1536px. Mobile product grid 1–2 columns depending on available width, tablet 2–3, desktop 3–4. Filter drawer on mobile, sidebar on desktop. Minimum touch target aim 44×44px; no horizontal overflow except deliberate table/compare scroll. Respect reduced motion; never depend on hover. Use local licensed product photos and responsive image variants. No dark mode required in V1.

## 3. Technology decisions

| Concern | Proposed selection |
|---|---|
| UI | React + TypeScript (strict) |
| Build | Vite, npm, lockfile committed |
| Styling | Tailwind CSS + CSS design tokens |
| Accessible primitives | shadcn/ui components with underlying accessible primitives |
| Routing | React Router |
| Server state | TanStack Query |
| HTTP | Axios (single configured client) |
| Client state | Zustand only for cross-route UI/comparison state; React state for local UI |
| Forms | React Hook Form + Zod |
| Icons | Lucide React |
| Charts | Recharts, lazy loaded on reports |
| Notifications | Sonner; inline errors for actionable failures |
| Testing | Vitest, React Testing Library, MSW, Playwright, axe |
| Quality | ESLint, Prettier, TypeScript, CI |
| API contracts | OpenAPI-generated types if backend exposes a maintained specification; otherwise reviewed manual DTO types |

Use a single SPA with separate customer/admin/delivery layouts. Deploy frontend static assets through HTTPS/CDN. A separate admin deployment or SSR is not required for V1; evaluate SEO requirements before public launch. Pin compatible dependency versions at initialization; no exact versions are claimed here. Node LTS and package compatibility must be checked when implementing.

## 4. Architecture and dependency rules

```mermaid
flowchart TD
  A[Routes and role guards] --> B[Layouts and feature pages]
  B --> C[Feature components and forms]
  B --> D[Feature query and mutation hooks]
  C --> E[Shared UI and utilities]
  D --> F[Feature API adapters and DTO mapping]
  F --> G[Shared Axios client]
  G --> H[Spring Boot REST API]
  H --> I[PostgreSQL]
```

- `app` composes providers and routes, never contains business logic. `features` own their domain. `shared` never imports features. A feature may consume another feature's documented public exports, not internal files. Prefer orchestrating multi-feature flows at page/app level to avoid circular dependencies.
- Pages orchestrate data fetching, form state and navigation; components receive typed props and emit events. API adapters handle DTO mapping, query hooks handle remote state and cache invalidation, schemas validate input, utilities stay pure.
- Backend is the source of truth for authorization, price, taxes, fees, stock, reservations, order transitions, OTP, refund eligibility and audit logs. Client checks improve UX only.
- Server state belongs in TanStack Query, not duplicated in Zustand. URL search parameters own catalogue filters, sorting and pagination. Local state owns transient component interactions. Never put credentials or sensitive customer data into persisted Zustand stores.
- File conventions: PascalCase components/pages; camelCase hooks/utilities; `*.api.ts`, `*.queries.ts`, `*.schemas.ts`, `*.types.ts`, `*.mappers.ts`, `*.test.ts(x)`; use `index.ts` only for feature public interfaces. Named exports by default; route modules can use default exports as needed for lazy loading. Use `@/` alias consistently.

## 5. Complete target folder structure

The following is the target inventory, not a requirement to create empty files on day one. Add files when their feature is implemented. Every leaf in the tree is described either inline or in the subsequent feature manifest. Test files may be colocated as features grow.

```text
laptophub-frontend/
├── public/
│   ├── favicon.svg  # Brand icon
│   └── robots.txt  # Public crawler policy; not authorization
├── src/
│   ├── main.tsx  # React entry; mount root and providers
│   ├── app/
│   │   ├── App.tsx  # Application root
│   │   ├── providers.tsx  # Query, auth and toast providers
│   │   ├── router.tsx  # Lazy route definitions
│   │   ├── routePaths.ts  # Central route constants
│   │   ├── queryClient.ts  # Global Query defaults
│   │   ├── guards/
│   │   │   ├── RequireAuth.tsx  # Require authenticated session
│   │   │   ├── RequireRole.tsx  # Require allowed role
│   │   │   ├── RequireVerifiedPhone.tsx  # Checkout verification guard
│   │   │   └── GuestOnly.tsx  # Redirect signed-in users from auth pages
│   │   └── errors/
│   │       ├── RootErrorBoundary.tsx  # Unexpected render errors
│   │       ├── RouteErrorPage.tsx  # Route failures
│   │       ├── NotFoundPage.tsx  # 404
│   │       ├── ForbiddenPage.tsx  # 403
│   │       └── MaintenancePage.tsx  # Service unavailable UI
│   ├── assets/
│   │   ├── logo.svg  # Brand logo
│   │   └── images/
│   │       └── README.md  # Licensed imagery and optimization rules
│   ├── styles/
│   │   ├── globals.css  # Reset, base styles and Tailwind entry
│   │   └── tokens.css  # Approved semantic design tokens
│   ├── layouts/
│   │   ├── StorefrontLayout.tsx  # Public/customer shell
│   │   ├── AccountLayout.tsx  # Customer account navigation
│   │   ├── AdminLayout.tsx  # Desktop admin shell
│   │   ├── DeliveryLayout.tsx  # Mobile delivery shell
│   │   └── AuthLayout.tsx  # Authentication shell
│   ├── shared/
│   │   ├── ui/
│   │   │   ├── Button.tsx  # Variants, loading and disabled states
│   │   │   ├── IconButton.tsx  # Accessible icon-only controls
│   │   │   ├── Input.tsx  # Text field
│   │   │   ├── Textarea.tsx  # Multi-line field
│   │   │   ├── Select.tsx  # Accessible selection
│   │   │   ├── Checkbox.tsx  # Boolean selection
│   │   │   ├── RadioGroup.tsx  # Single choice
│   │   │   ├── Switch.tsx  # Toggle
│   │   │   ├── Label.tsx  # Accessible field label
│   │   │   ├── FieldError.tsx  # Linked validation message
│   │   │   ├── FormField.tsx  # Label, help and error composition
│   │   │   ├── Card.tsx  # Surface container
│   │   │   ├── Badge.tsx  # Semantic status
│   │   │   ├── Dialog.tsx  # Modal with focus management
│   │   │   ├── Drawer.tsx  # Mobile overlay
│   │   │   ├── DropdownMenu.tsx  # Action menu
│   │   │   ├── Tabs.tsx  # Section navigation
│   │   │   ├── Tooltip.tsx  # Supplementary help
│   │   │   ├── Accordion.tsx  # Expandable specifications
│   │   │   ├── Table.tsx  # Semantic table primitives
│   │   │   ├── Pagination.tsx  # Page navigation
│   │   │   ├── Skeleton.tsx  # Loading placeholders
│   │   │   ├── Spinner.tsx  # Loading indicator
│   │   │   ├── Alert.tsx  # Inline feedback
│   │   │   ├── Separator.tsx  # Visual divider
│   │   │   ├── Breadcrumbs.tsx  # Navigation hierarchy
│   │   │   ├── Avatar.tsx  # Account identity display
│   │   │   ├── Image.tsx  # Responsive image with fallback
│   │   │   ├── ToastProvider.tsx  # Global toast renderer
│   │   │   └── ConfirmDialog.tsx  # Explicit confirmation for destructive actions
│   │   ├── components/
│   │   │   ├── Header.tsx  # Store logo, search, nav, cart/account
│   │   │   ├── Footer.tsx  # Policy and support links
│   │   │   ├── MobileNav.tsx  # Responsive navigation drawer
│   │   │   ├── SearchBar.tsx  # Search input and debounced submission
│   │   │   ├── CartBadge.tsx  # Cart count presentation
│   │   │   ├── AccountMenu.tsx  # Profile and logout menu
│   │   │   ├── AdminSidebar.tsx  # Permission-aware admin links
│   │   │   ├── AdminTopbar.tsx  # Page and session controls
│   │   │   ├── DeliveryNav.tsx  # Mobile task navigation
│   │   │   ├── PageContainer.tsx  # Consistent content width
│   │   │   ├── PageHeading.tsx  # Page title and actions
│   │   │   ├── EmptyState.tsx  # No results and next action
│   │   │   ├── ErrorState.tsx  # Readable error and retry
│   │   │   ├── OfflineBanner.tsx  # Connectivity hint
│   │   │   ├── LoadingScreen.tsx  # Initial app/session loading
│   │   │   ├── ProductCardSkeleton.tsx  # Catalogue placeholder
│   │   │   ├── DataTable.tsx  # Accessible sortable table with controlled pagination
│   │   │   ├── Money.tsx  # Locale-aware amount display
│   │   │   ├── StatusBadge.tsx  # Status text plus semantic color
│   │   │   ├── ErrorSummary.tsx  # Accessible linked form errors
│   │   │   ├── SkipLink.tsx  # Skip to main content
│   │   │   └── UnsavedChangesDialog.tsx  # Confirm leaving dirty forms
│   │   ├── api/
│   │   │   ├── httpClient.ts  # Axios instance, base URL, timeout, interceptors
│   │   │   ├── authTransport.ts  # Session refresh coordinator and request replay policy
│   │   │   ├── apiError.ts  # Normalize errors to typed domain shape
│   │   │   ├── apiTypes.ts  # Common response and pagination types
│   │   │   ├── requestId.ts  # Correlation ID helper if supported
│   │   │   └── generated/
│   │   │       └── README.md  # Generated OpenAPI types; never hand-edit generated output
│   │   ├── config/
│   │   │   ├── env.ts  # Validate public build configuration
│   │   │   ├── constants.ts  # Non-business UI constants
│   │   │   └── permissions.ts  # Map confirmed role/capability codes to UI controls
│   │   ├── hooks/
│   │   │   ├── useDebouncedValue.ts  # Debounce search input
│   │   │   ├── useMediaQuery.ts  # Responsive UI behavior
│   │   │   ├── useOnlineStatus.ts  # Connectivity events
│   │   │   ├── useDocumentTitle.ts  # Document title
│   │   │   └── useUnsavedChanges.ts  # Warn on dirty form navigation
│   │   ├── utils/
│   │   │   ├── formatMoney.ts  # LKR formatting; no financial arithmetic
│   │   │   ├── formatDate.ts  # Asia/Colombo display and explicit timezone
│   │   │   ├── formatPhone.ts  # Normalize supported Sri Lankan phone numbers
│   │   │   ├── safeRedirect.ts  # Allow internal redirect paths only
│   │   │   ├── queryParams.ts  # Parse and serialize URL filters
│   │   │   ├── fileValidation.ts  # Client-side file size/type checks
│   │   │   ├── cn.ts  # Class name composition
│   │   │   └── assertNever.ts  # Exhaustive TypeScript checks
│   │   ├── validation/
│   │   │   ├── common.schemas.ts  # Reusable fields; only confirmed backend constraints
│   │   │   └── validationMessages.ts  # Consistent user-facing error strings
│   │   └── types/
│   │       ├── common.types.ts  # Shared identifiers and primitives
│   │       └── env.d.ts  # Vite environment declarations
│   ├── features/
│   │   ├── home/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── HomePage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── HeroBanner.tsx  # Feature UI component
│   │   │   │   ├── ShopByPurpose.tsx  # Feature UI component
│   │   │   │   ├── FeaturedProducts.tsx  # Feature UI component
│   │   │   │   ├── BrandStrip.tsx  # Feature UI component
│   │   │   │   └── TrustBar.tsx  # Feature UI component
│   │   │   └── tests/
│   │   │       └── home.test.tsx  # Feature behavior tests
│   │   ├── auth/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── LoginPage.tsx  # Route-level page
│   │   │   │   ├── RegisterPage.tsx  # Route-level page
│   │   │   │   ├── ForgotPasswordPage.tsx  # Route-level page
│   │   │   │   ├── ResetPasswordPage.tsx  # Route-level page
│   │   │   │   └── VerifyPhonePage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── LoginForm.tsx  # Feature UI component
│   │   │   │   ├── RegisterForm.tsx  # Feature UI component
│   │   │   │   ├── ForgotPasswordForm.tsx  # Feature UI component
│   │   │   │   ├── ResetPasswordForm.tsx  # Feature UI component
│   │   │   │   ├── OtpForm.tsx  # Feature UI component
│   │   │   │   ├── ResendOtpButton.tsx  # Feature UI component
│   │   │   │   └── SessionExpiredDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── auth.api.ts  # Typed HTTP operations
│   │   │   │   └── auth.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── auth.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── auth.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── auth.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── auth.test.tsx  # Feature behavior tests
│   │   │       └── auth.schemas.test.ts  # Validation boundary tests
│   │   ├── catalogue/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── ProductListPage.tsx  # Route-level page
│   │   │   │   └── ProductDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ProductGrid.tsx  # Feature UI component
│   │   │   │   ├── ProductCard.tsx  # Feature UI component
│   │   │   │   ├── ProductFilters.tsx  # Feature UI component
│   │   │   │   ├── FilterDrawer.tsx  # Feature UI component
│   │   │   │   ├── PriceRangeFilter.tsx  # Feature UI component
│   │   │   │   ├── SortSelect.tsx  # Feature UI component
│   │   │   │   ├── ActiveFilters.tsx  # Feature UI component
│   │   │   │   ├── ProductGallery.tsx  # Feature UI component
│   │   │   │   ├── ProductSpecifications.tsx  # Feature UI component
│   │   │   │   ├── ProductAvailability.tsx  # Feature UI component
│   │   │   │   ├── ProductSearchResults.tsx  # Feature UI component
│   │   │   │   ├── AddToCartButton.tsx  # Feature UI component
│   │   │   │   └── CompareButton.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── catalogue.api.ts  # Typed HTTP operations
│   │   │   │   └── catalogue.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── catalogue.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── catalogue.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── catalogue.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── catalogue.test.tsx  # Feature behavior tests
│   │   │       └── catalogue.schemas.test.ts  # Validation boundary tests
│   │   ├── comparison/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── ComparePage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ComparisonTray.tsx  # Feature UI component
│   │   │   │   ├── ComparisonTable.tsx  # Feature UI component
│   │   │   │   ├── ComparisonProductPicker.tsx  # Feature UI component
│   │   │   │   └── DifferenceToggle.tsx  # Feature UI component
│   │   │   ├── tests/
│   │   │   │   └── comparison.test.tsx  # Feature behavior tests
│   │   │   └── stores/
│   │   │       └── comparison.store.ts  # Bounded public product ID selection; optional persistence
│   │   ├── cart/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── CartPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── CartItem.tsx  # Feature UI component
│   │   │   │   ├── CartItemList.tsx  # Feature UI component
│   │   │   │   ├── QuantityControl.tsx  # Feature UI component
│   │   │   │   ├── CartSummary.tsx  # Feature UI component
│   │   │   │   └── CartConflictAlert.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── cart.api.ts  # Typed HTTP operations
│   │   │   │   └── cart.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── cart.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── cart.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── cart.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── cart.test.tsx  # Feature behavior tests
│   │   │       └── cart.schemas.test.ts  # Validation boundary tests
│   │   ├── checkout/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── CheckoutPage.tsx  # Route-level page
│   │   │   │   └── OrderSuccessPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── CheckoutStepper.tsx  # Feature UI component
│   │   │   │   ├── DeliveryAddressForm.tsx  # Feature UI component
│   │   │   │   ├── DeliveryAddressSelector.tsx  # Feature UI component
│   │   │   │   ├── DistrictSelect.tsx  # Feature UI component
│   │   │   │   ├── DeliveryFeeSummary.tsx  # Feature UI component
│   │   │   │   ├── CodPaymentPanel.tsx  # Feature UI component
│   │   │   │   ├── OrderReview.tsx  # Feature UI component
│   │   │   │   ├── PlaceOrderButton.tsx  # Feature UI component
│   │   │   │   └── ReservationNotice.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── checkout.api.ts  # Typed HTTP operations
│   │   │   │   └── checkout.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── checkout.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── checkout.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── checkout.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── checkout.test.tsx  # Feature behavior tests
│   │   │       └── checkout.schemas.test.ts  # Validation boundary tests
│   │   ├── account/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── ProfilePage.tsx  # Route-level page
│   │   │   │   └── AddressesPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ProfileForm.tsx  # Feature UI component
│   │   │   │   ├── AddressCard.tsx  # Feature UI component
│   │   │   │   ├── AddressForm.tsx  # Feature UI component
│   │   │   │   └── DeleteAddressDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── account.api.ts  # Typed HTTP operations
│   │   │   │   └── account.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── account.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── account.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── account.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── account.test.tsx  # Feature behavior tests
│   │   │       └── account.schemas.test.ts  # Validation boundary tests
│   │   ├── orders/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── MyOrdersPage.tsx  # Route-level page
│   │   │   │   └── OrderDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── OrderCard.tsx  # Feature UI component
│   │   │   │   ├── OrderList.tsx  # Feature UI component
│   │   │   │   ├── OrderStatusTimeline.tsx  # Feature UI component
│   │   │   │   ├── OrderItems.tsx  # Feature UI component
│   │   │   │   ├── OrderTotals.tsx  # Feature UI component
│   │   │   │   ├── CancelOrderDialog.tsx  # Feature UI component
│   │   │   │   └── TrackingDetails.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── orders.api.ts  # Typed HTTP operations
│   │   │   │   └── orders.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── orders.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── orders.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── orders.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── orders.test.tsx  # Feature behavior tests
│   │   │       └── orders.schemas.test.ts  # Validation boundary tests
│   │   ├── returns/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── MyReturnsPage.tsx  # Route-level page
│   │   │   │   ├── ReturnRequestPage.tsx  # Route-level page
│   │   │   │   └── ReturnDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ReturnItemSelector.tsx  # Feature UI component
│   │   │   │   ├── ReturnRequestForm.tsx  # Feature UI component
│   │   │   │   ├── ReturnEligibilityNotice.tsx  # Feature UI component
│   │   │   │   ├── ReturnStatusTimeline.tsx  # Feature UI component
│   │   │   │   └── RefundSummary.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── returns.api.ts  # Typed HTTP operations
│   │   │   │   └── returns.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── returns.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── returns.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── returns.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── returns.test.tsx  # Feature behavior tests
│   │   │       └── returns.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-dashboard/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── AdminDashboardPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── KpiCard.tsx  # Feature UI component
│   │   │   │   ├── SalesChart.tsx  # Feature UI component
│   │   │   │   ├── OrderStatusChart.tsx  # Feature UI component
│   │   │   │   ├── RecentOrdersTable.tsx  # Feature UI component
│   │   │   │   └── LowStockPanel.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-dashboard.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-dashboard.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-dashboard.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-dashboard.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-dashboard.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-dashboard.test.tsx  # Feature behavior tests
│   │   │       └── admin-dashboard.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-products/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminProductsPage.tsx  # Route-level page
│   │   │   │   ├── CreateProductPage.tsx  # Route-level page
│   │   │   │   ├── EditProductPage.tsx  # Route-level page
│   │   │   │   └── AdminBrandsPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ProductForm.tsx  # Feature UI component
│   │   │   │   ├── SpecificationFields.tsx  # Feature UI component
│   │   │   │   ├── ProductImageUploader.tsx  # Feature UI component
│   │   │   │   ├── ProductTable.tsx  # Feature UI component
│   │   │   │   ├── BrandForm.tsx  # Feature UI component
│   │   │   │   ├── BrandTable.tsx  # Feature UI component
│   │   │   │   └── DeactivateProductDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-products.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-products.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-products.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-products.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-products.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-products.test.tsx  # Feature behavior tests
│   │   │       └── admin-products.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-inventory/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── InventoryPage.tsx  # Route-level page
│   │   │   │   ├── SerialNumbersPage.tsx  # Route-level page
│   │   │   │   └── StockMovementPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── InventoryTable.tsx  # Feature UI component
│   │   │   │   ├── StockSummary.tsx  # Feature UI component
│   │   │   │   ├── StockAdjustmentForm.tsx  # Feature UI component
│   │   │   │   ├── SerialNumberForm.tsx  # Feature UI component
│   │   │   │   ├── SerialNumberTable.tsx  # Feature UI component
│   │   │   │   ├── SerialAssignmentDialog.tsx  # Feature UI component
│   │   │   │   └── StockMovementTable.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-inventory.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-inventory.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-inventory.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-inventory.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-inventory.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-inventory.test.tsx  # Feature behavior tests
│   │   │       └── admin-inventory.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-orders/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminOrdersPage.tsx  # Route-level page
│   │   │   │   └── AdminOrderDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── AdminOrderTable.tsx  # Feature UI component
│   │   │   │   ├── OrderActionPanel.tsx  # Feature UI component
│   │   │   │   ├── ConfirmOrderDialog.tsx  # Feature UI component
│   │   │   │   ├── ShipOrderDialog.tsx  # Feature UI component
│   │   │   │   ├── CancelAdminOrderDialog.tsx  # Feature UI component
│   │   │   │   └── ReservationStatus.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-orders.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-orders.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-orders.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-orders.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-orders.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-orders.test.tsx  # Feature behavior tests
│   │   │       └── admin-orders.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-delivery/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminDeliveriesPage.tsx  # Route-level page
│   │   │   │   └── DeliveryChargesPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── DeliveryAssignmentForm.tsx  # Feature UI component
│   │   │   │   ├── DeliveryTable.tsx  # Feature UI component
│   │   │   │   ├── DeliveryAttemptHistory.tsx  # Feature UI component
│   │   │   │   ├── DistrictFeeForm.tsx  # Feature UI component
│   │   │   │   └── DistrictFeeTable.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-delivery.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-delivery.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-delivery.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-delivery.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-delivery.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-delivery.test.tsx  # Feature behavior tests
│   │   │       └── admin-delivery.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-customers/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminCustomersPage.tsx  # Route-level page
│   │   │   │   └── AdminCustomerDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── CustomerTable.tsx  # Feature UI component
│   │   │   │   ├── CustomerDetailPanel.tsx  # Feature UI component
│   │   │   │   └── CustomerAccountActionDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-customers.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-customers.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-customers.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-customers.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-customers.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-customers.test.tsx  # Feature behavior tests
│   │   │       └── admin-customers.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-staff/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── AdminStaffPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── StaffTable.tsx  # Feature UI component
│   │   │   │   ├── StaffForm.tsx  # Feature UI component
│   │   │   │   ├── RoleSelector.tsx  # Feature UI component
│   │   │   │   └── StaffAccountActionDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-staff.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-staff.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-staff.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-staff.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-staff.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-staff.test.tsx  # Feature behavior tests
│   │   │       └── admin-staff.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-returns/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminReturnsPage.tsx  # Route-level page
│   │   │   │   ├── AdminReturnDetailPage.tsx  # Route-level page
│   │   │   │   └── AdminRefundsPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ReturnTable.tsx  # Feature UI component
│   │   │   │   ├── ReturnReviewPanel.tsx  # Feature UI component
│   │   │   │   ├── InspectionForm.tsx  # Feature UI component
│   │   │   │   ├── RefundForm.tsx  # Feature UI component
│   │   │   │   └── RefundTable.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-returns.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-returns.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-returns.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-returns.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-returns.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-returns.test.tsx  # Feature behavior tests
│   │   │       └── admin-returns.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-reports/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── ReportsPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── ReportFilters.tsx  # Feature UI component
│   │   │   │   ├── SalesReportTable.tsx  # Feature UI component
│   │   │   │   ├── InventoryReportTable.tsx  # Feature UI component
│   │   │   │   ├── ReportChart.tsx  # Feature UI component
│   │   │   │   └── ExportButton.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-reports.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-reports.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-reports.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-reports.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-reports.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-reports.test.tsx  # Feature behavior tests
│   │   │       └── admin-reports.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-audit/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   └── AuditLogsPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── AuditLogTable.tsx  # Feature UI component
│   │   │   │   ├── AuditLogFilters.tsx  # Feature UI component
│   │   │   │   └── AuditLogDetailDialog.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-audit.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-audit.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-audit.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-audit.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-audit.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-audit.test.tsx  # Feature behavior tests
│   │   │       └── admin-audit.schemas.test.ts  # Validation boundary tests
│   │   ├── admin-settings/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AdminSettingsPage.tsx  # Route-level page
│   │   │   │   └── AdminSecurityPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── StoreSettingsForm.tsx  # Feature UI component
│   │   │   │   ├── ChangePasswordForm.tsx  # Feature UI component
│   │   │   │   └── MfaSetupPanel.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── admin-settings.api.ts  # Typed HTTP operations
│   │   │   │   └── admin-settings.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── admin-settings.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── admin-settings.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── admin-settings.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── admin-settings.test.tsx  # Feature behavior tests
│   │   │       └── admin-settings.schemas.test.ts  # Validation boundary tests
│   │   ├── delivery/
│   │   │   ├── index.ts  # Public feature exports
│   │   │   ├── pages/
│   │   │   │   ├── AssignedDeliveriesPage.tsx  # Route-level page
│   │   │   │   └── DeliveryDetailPage.tsx  # Route-level page
│   │   │   ├── components/
│   │   │   │   ├── DeliveryTaskCard.tsx  # Feature UI component
│   │   │   │   ├── DeliveryAddressPanel.tsx  # Feature UI component
│   │   │   │   ├── CodAmountPanel.tsx  # Feature UI component
│   │   │   │   ├── DeliveryActionPanel.tsx  # Feature UI component
│   │   │   │   ├── FailedAttemptForm.tsx  # Feature UI component
│   │   │   │   ├── CashCollectionForm.tsx  # Feature UI component
│   │   │   │   └── ReturnToStorePanel.tsx  # Feature UI component
│   │   │   ├── api/
│   │   │   │   ├── delivery.api.ts  # Typed HTTP operations
│   │   │   │   └── delivery.mappers.ts  # DTO to domain mapping
│   │   │   ├── hooks/
│   │   │   │   └── delivery.queries.ts  # Query keys, queries and mutations
│   │   │   ├── schemas/
│   │   │   │   └── delivery.schemas.ts  # Zod input schemas
│   │   │   ├── types/
│   │   │   │   └── delivery.types.ts  # DTO and domain types
│   │   │   └── tests/
│   │   │       ├── delivery.test.tsx  # Feature behavior tests
│   │   │       └── delivery.schemas.test.ts  # Validation boundary tests
│   │   └── info/
│   │       ├── index.ts  # Public feature exports
│   │       ├── pages/
│   │       │   ├── AboutPage.tsx  # Route-level page
│   │       │   ├── ContactPage.tsx  # Route-level page
│   │       │   ├── WarrantyPage.tsx  # Route-level page
│   │       │   ├── DeliveryPolicyPage.tsx  # Route-level page
│   │       │   ├── ReturnPolicyPage.tsx  # Route-level page
│   │       │   ├── PrivacyPage.tsx  # Route-level page
│   │       │   └── TermsPage.tsx  # Route-level page
│   │       ├── components/
│   │       │   ├── PolicyContent.tsx  # Feature UI component
│   │       │   └── ContactDetails.tsx  # Feature UI component
│   │       └── tests/
│   │           └── info.test.tsx  # Feature behavior tests
│   ├── stores/
│   │   └── ui.store.ts  # Non-sensitive global presentation state; no remote cache
│   ├── mocks/
│   │   ├── browser.ts  # Explicit dev-only MSW worker
│   │   ├── server.ts  # Node test MSW server
│   │   ├── handlers.ts  # Aggregate test handlers
│   │   └── fixtures/
│   │       └── README.md  # Synthetic deterministic fixtures, never real personal data
│   └── test/
│       ├── setup.ts  # Test setup and cleanup
│       ├── renderWithProviders.tsx  # Isolated provider wrapper
│       └── factories.ts  # Test data builders
├── e2e/
│   ├── auth.spec.ts  # Authentication and role isolation
│   ├── catalogue.spec.ts  # Search, filters, details and comparison
│   ├── checkout.spec.ts  # Verified COD checkout and stock conflicts
│   ├── admin.spec.ts  # Product/inventory/order management
│   ├── delivery.spec.ts  # Assigned deliveries and failed attempts
│   ├── returns.spec.ts  # Eligible partial return flow
│   ├── accessibility.spec.ts  # Critical page accessibility checks
│   └── fixtures.ts  # Isolated test identities and setup
├── docs/
│   ├── api-contract.md  # Confirmed endpoint/DTO/status mapping
│   ├── design-system.md  # Tokens and UI conventions
│   ├── security.md  # Session, threats and release checklist
│   ├── testing.md  # Test procedures
│   └── adr/
│       └── 0001-frontend-architecture.md  # Architecture decision record
├── .github/
│   └── workflows/
│       └── frontend-ci.yml  # Lint, typecheck, unit tests, build and isolated E2E
├── .env.example  # Public config names only
├── .gitignore  # Exclude local config, build and coverage
├── .editorconfig  # Formatting basics
├── .prettierrc.json  # Formatter settings
├── eslint.config.js  # Lint and dependency rules
├── index.html  # HTML shell and base metadata
├── package.json  # Dependencies and scripts
├── package-lock.json  # Reproducible dependency lock
├── tsconfig.json  # TypeScript configuration references
├── tsconfig.app.json  # Strict application TS settings
├── tsconfig.node.json  # Build-tool TS settings
├── vite.config.ts  # Build, alias, optional dev proxy
├── vitest.config.ts  # Unit/component test config
├── playwright.config.ts  # Browser test configuration
└── README.md  # Setup, commands and architecture summary
```

## 6. Feature file responsibilities

Every feature page named below is a route-level composition of its listed components. Each component has a single responsibility; extract further only when there is meaningful reuse or complexity. All `*.api.ts` files call the shared client, `*.mappers.ts` normalize DTOs without changing business values, `*.queries.ts` own keys and mutation invalidation, `*.schemas.ts` validate forms, `*.types.ts` define contracts, and tests verify behavior. Read-only features may omit unused mutation/schema files.

### 6.1 `home`

Home composition; featured data uses catalogue query exports.

**Pages:** `HomePage.tsx`.

| Component file | Responsibility |
|---|---|
| `HeroBanner.tsx` | Present or control hero banner within this feature; receive typed props and emit relevant actions. |
| `ShopByPurpose.tsx` | Present or control shop by purpose within this feature; receive typed props and emit relevant actions. |
| `FeaturedProducts.tsx` | Present or control featured products within this feature; receive typed props and emit relevant actions. |
| `BrandStrip.tsx` | Present or control brand strip within this feature; receive typed props and emit relevant actions. |
| `TrustBar.tsx` | Present or control trust bar within this feature; receive typed props and emit relevant actions. |

### 6.2 `auth`

Session bootstrap, sign-in/out, registration, password recovery, OTP.

**Pages:** `LoginPage.tsx`, `RegisterPage.tsx`, `ForgotPasswordPage.tsx`, `ResetPasswordPage.tsx`, `VerifyPhonePage.tsx`.

| Component file | Responsibility |
|---|---|
| `LoginForm.tsx` | Collect and validate login input; submit through feature mutation; show field/server errors. |
| `RegisterForm.tsx` | Collect and validate register input; submit through feature mutation; show field/server errors. |
| `ForgotPasswordForm.tsx` | Collect and validate forgot password input; submit through feature mutation; show field/server errors. |
| `ResetPasswordForm.tsx` | Collect and validate reset password input; submit through feature mutation; show field/server errors. |
| `OtpForm.tsx` | Collect and validate otp input; submit through feature mutation; show field/server errors. |
| `ResendOtpButton.tsx` | Trigger resend otp; expose disabled/loading and accessible label. |
| `SessionExpiredDialog.tsx` | Confirm or present session expired; manage focus and pending/error state. |

### 6.3 `catalogue`

Public list, search, details and facets.

**Pages:** `ProductListPage.tsx`, `ProductDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ProductGrid.tsx` | Present or control product grid within this feature; receive typed props and emit relevant actions. |
| `ProductCard.tsx` | Present or control product card within this feature; receive typed props and emit relevant actions. |
| `ProductFilters.tsx` | Present or control product filters within this feature; receive typed props and emit relevant actions. |
| `FilterDrawer.tsx` | Present or control filter drawer within this feature; receive typed props and emit relevant actions. |
| `PriceRangeFilter.tsx` | Present or control price range filter within this feature; receive typed props and emit relevant actions. |
| `SortSelect.tsx` | Present or control sort select within this feature; receive typed props and emit relevant actions. |
| `ActiveFilters.tsx` | Present or control active filters within this feature; receive typed props and emit relevant actions. |
| `ProductGallery.tsx` | Present or control product gallery within this feature; receive typed props and emit relevant actions. |
| `ProductSpecifications.tsx` | Present or control product specifications within this feature; receive typed props and emit relevant actions. |
| `ProductAvailability.tsx` | Present or control product availability within this feature; receive typed props and emit relevant actions. |
| `ProductSearchResults.tsx` | Present or control product search results within this feature; receive typed props and emit relevant actions. |
| `AddToCartButton.tsx` | Trigger add to cart; expose disabled/loading and accessible label. |
| `CompareButton.tsx` | Trigger compare; expose disabled/loading and accessible label. |

### 6.4 `comparison`

Client comparison IDs and fresh catalogue data; max three proposed.

**Pages:** `ComparePage.tsx`.

| Component file | Responsibility |
|---|---|
| `ComparisonTray.tsx` | Present or control comparison tray within this feature; receive typed props and emit relevant actions. |
| `ComparisonTable.tsx` | Render comparison records with accessible headers, loading/empty/error and relevant pagination. |
| `ComparisonProductPicker.tsx` | Present or control comparison product picker within this feature; receive typed props and emit relevant actions. |
| `DifferenceToggle.tsx` | Present or control difference toggle within this feature; receive typed props and emit relevant actions. |

### 6.5 `cart`

Authenticated server cart and quantity changes.

**Pages:** `CartPage.tsx`.

| Component file | Responsibility |
|---|---|
| `CartItem.tsx` | Present or control cart item within this feature; receive typed props and emit relevant actions. |
| `CartItemList.tsx` | Present or control cart item list within this feature; receive typed props and emit relevant actions. |
| `QuantityControl.tsx` | Present or control quantity control within this feature; receive typed props and emit relevant actions. |
| `CartSummary.tsx` | Present or control cart summary within this feature; receive typed props and emit relevant actions. |
| `CartConflictAlert.tsx` | Present or control cart conflict alert within this feature; receive typed props and emit relevant actions. |

### 6.6 `checkout`

Verified checkout, server quote, idempotent order submission.

**Pages:** `CheckoutPage.tsx`, `OrderSuccessPage.tsx`.

| Component file | Responsibility |
|---|---|
| `CheckoutStepper.tsx` | Present or control checkout stepper within this feature; receive typed props and emit relevant actions. |
| `DeliveryAddressForm.tsx` | Collect and validate delivery address input; submit through feature mutation; show field/server errors. |
| `DeliveryAddressSelector.tsx` | Present or control delivery address selector within this feature; receive typed props and emit relevant actions. |
| `DistrictSelect.tsx` | Present or control district select within this feature; receive typed props and emit relevant actions. |
| `DeliveryFeeSummary.tsx` | Present or control delivery fee summary within this feature; receive typed props and emit relevant actions. |
| `CodPaymentPanel.tsx` | Present or control cod payment panel within this feature; receive typed props and emit relevant actions. |
| `OrderReview.tsx` | Present or control order review within this feature; receive typed props and emit relevant actions. |
| `PlaceOrderButton.tsx` | Trigger place order; expose disabled/loading and accessible label. |
| `ReservationNotice.tsx` | Present or control reservation notice within this feature; receive typed props and emit relevant actions. |

### 6.7 `account`

Profile and delivery address management.

**Pages:** `ProfilePage.tsx`, `AddressesPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ProfileForm.tsx` | Collect and validate profile input; submit through feature mutation; show field/server errors. |
| `AddressCard.tsx` | Present or control address card within this feature; receive typed props and emit relevant actions. |
| `AddressForm.tsx` | Collect and validate address input; submit through feature mutation; show field/server errors. |
| `DeleteAddressDialog.tsx` | Confirm or present delete address; manage focus and pending/error state. |

### 6.8 `orders`

Customer orders, tracking and allowed cancellation.

**Pages:** `MyOrdersPage.tsx`, `OrderDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `OrderCard.tsx` | Present or control order card within this feature; receive typed props and emit relevant actions. |
| `OrderList.tsx` | Present or control order list within this feature; receive typed props and emit relevant actions. |
| `OrderStatusTimeline.tsx` | Present or control order status timeline within this feature; receive typed props and emit relevant actions. |
| `OrderItems.tsx` | Present or control order items within this feature; receive typed props and emit relevant actions. |
| `OrderTotals.tsx` | Present or control order totals within this feature; receive typed props and emit relevant actions. |
| `CancelOrderDialog.tsx` | Confirm or present cancel order; manage focus and pending/error state. |
| `TrackingDetails.tsx` | Present or control tracking details within this feature; receive typed props and emit relevant actions. |

### 6.9 `returns`

Eligible partial/full customer returns.

**Pages:** `MyReturnsPage.tsx`, `ReturnRequestPage.tsx`, `ReturnDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ReturnItemSelector.tsx` | Present or control return item selector within this feature; receive typed props and emit relevant actions. |
| `ReturnRequestForm.tsx` | Collect and validate return request input; submit through feature mutation; show field/server errors. |
| `ReturnEligibilityNotice.tsx` | Present or control return eligibility notice within this feature; receive typed props and emit relevant actions. |
| `ReturnStatusTimeline.tsx` | Present or control return status timeline within this feature; receive typed props and emit relevant actions. |
| `RefundSummary.tsx` | Present or control refund summary within this feature; receive typed props and emit relevant actions. |

### 6.10 `admin-dashboard`

Backend-authorized aggregate metrics.

**Pages:** `AdminDashboardPage.tsx`.

| Component file | Responsibility |
|---|---|
| `KpiCard.tsx` | Present or control kpi card within this feature; receive typed props and emit relevant actions. |
| `SalesChart.tsx` | Visualize sales data; provide textual equivalent and empty state. |
| `OrderStatusChart.tsx` | Visualize order status data; provide textual equivalent and empty state. |
| `RecentOrdersTable.tsx` | Render recent orders records with accessible headers, loading/empty/error and relevant pagination. |
| `LowStockPanel.tsx` | Present or control low stock panel within this feature; receive typed props and emit relevant actions. |

### 6.11 `admin-products`

Product and brand administration.

**Pages:** `AdminProductsPage.tsx`, `CreateProductPage.tsx`, `EditProductPage.tsx`, `AdminBrandsPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ProductForm.tsx` | Collect and validate product input; submit through feature mutation; show field/server errors. |
| `SpecificationFields.tsx` | Present or control specification fields within this feature; receive typed props and emit relevant actions. |
| `ProductImageUploader.tsx` | Present or control product image uploader within this feature; receive typed props and emit relevant actions. |
| `ProductTable.tsx` | Render product records with accessible headers, loading/empty/error and relevant pagination. |
| `BrandForm.tsx` | Collect and validate brand input; submit through feature mutation; show field/server errors. |
| `BrandTable.tsx` | Render brand records with accessible headers, loading/empty/error and relevant pagination. |
| `DeactivateProductDialog.tsx` | Confirm or present deactivate product; manage focus and pending/error state. |

### 6.12 `admin-inventory`

Physical/reserved/available stock and serial tracking.

**Pages:** `InventoryPage.tsx`, `SerialNumbersPage.tsx`, `StockMovementPage.tsx`.

| Component file | Responsibility |
|---|---|
| `InventoryTable.tsx` | Render inventory records with accessible headers, loading/empty/error and relevant pagination. |
| `StockSummary.tsx` | Present or control stock summary within this feature; receive typed props and emit relevant actions. |
| `StockAdjustmentForm.tsx` | Collect and validate stock adjustment input; submit through feature mutation; show field/server errors. |
| `SerialNumberForm.tsx` | Collect and validate serial number input; submit through feature mutation; show field/server errors. |
| `SerialNumberTable.tsx` | Render serial number records with accessible headers, loading/empty/error and relevant pagination. |
| `SerialAssignmentDialog.tsx` | Confirm or present serial assignment; manage focus and pending/error state. |
| `StockMovementTable.tsx` | Render stock movement records with accessible headers, loading/empty/error and relevant pagination. |

### 6.13 `admin-orders`

Order confirmation, serial assignment and shipment.

**Pages:** `AdminOrdersPage.tsx`, `AdminOrderDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `AdminOrderTable.tsx` | Render admin order records with accessible headers, loading/empty/error and relevant pagination. |
| `OrderActionPanel.tsx` | Present or control order action panel within this feature; receive typed props and emit relevant actions. |
| `ConfirmOrderDialog.tsx` | Confirm or present confirm order; manage focus and pending/error state. |
| `ShipOrderDialog.tsx` | Confirm or present ship order; manage focus and pending/error state. |
| `CancelAdminOrderDialog.tsx` | Confirm or present cancel admin order; manage focus and pending/error state. |
| `ReservationStatus.tsx` | Present or control reservation status within this feature; receive typed props and emit relevant actions. |

### 6.14 `admin-delivery`

Assignment, delivery tracking and district charges.

**Pages:** `AdminDeliveriesPage.tsx`, `DeliveryChargesPage.tsx`.

| Component file | Responsibility |
|---|---|
| `DeliveryAssignmentForm.tsx` | Collect and validate delivery assignment input; submit through feature mutation; show field/server errors. |
| `DeliveryTable.tsx` | Render delivery records with accessible headers, loading/empty/error and relevant pagination. |
| `DeliveryAttemptHistory.tsx` | Present or control delivery attempt history within this feature; receive typed props and emit relevant actions. |
| `DistrictFeeForm.tsx` | Collect and validate district fee input; submit through feature mutation; show field/server errors. |
| `DistrictFeeTable.tsx` | Render district fee records with accessible headers, loading/empty/error and relevant pagination. |

### 6.15 `admin-customers`

Authorized customer administration.

**Pages:** `AdminCustomersPage.tsx`, `AdminCustomerDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `CustomerTable.tsx` | Render customer records with accessible headers, loading/empty/error and relevant pagination. |
| `CustomerDetailPanel.tsx` | Present or control customer detail panel within this feature; receive typed props and emit relevant actions. |
| `CustomerAccountActionDialog.tsx` | Confirm or present customer account action; manage focus and pending/error state. |

### 6.16 `admin-staff`

Staff management and confirmed role assignment.

**Pages:** `AdminStaffPage.tsx`.

| Component file | Responsibility |
|---|---|
| `StaffTable.tsx` | Render staff records with accessible headers, loading/empty/error and relevant pagination. |
| `StaffForm.tsx` | Collect and validate staff input; submit through feature mutation; show field/server errors. |
| `RoleSelector.tsx` | Present or control role selector within this feature; receive typed props and emit relevant actions. |
| `StaffAccountActionDialog.tsx` | Confirm or present staff account action; manage focus and pending/error state. |

### 6.17 `admin-returns`

Review, inspection and refund processing.

**Pages:** `AdminReturnsPage.tsx`, `AdminReturnDetailPage.tsx`, `AdminRefundsPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ReturnTable.tsx` | Render return records with accessible headers, loading/empty/error and relevant pagination. |
| `ReturnReviewPanel.tsx` | Present or control return review panel within this feature; receive typed props and emit relevant actions. |
| `InspectionForm.tsx` | Collect and validate inspection input; submit through feature mutation; show field/server errors. |
| `RefundForm.tsx` | Collect and validate refund input; submit through feature mutation; show field/server errors. |
| `RefundTable.tsx` | Render refund records with accessible headers, loading/empty/error and relevant pagination. |

### 6.18 `admin-reports`

Authorized report data and optional confirmed export.

**Pages:** `ReportsPage.tsx`.

| Component file | Responsibility |
|---|---|
| `ReportFilters.tsx` | Present or control report filters within this feature; receive typed props and emit relevant actions. |
| `SalesReportTable.tsx` | Render sales report records with accessible headers, loading/empty/error and relevant pagination. |
| `InventoryReportTable.tsx` | Render inventory report records with accessible headers, loading/empty/error and relevant pagination. |
| `ReportChart.tsx` | Visualize report data; provide textual equivalent and empty state. |
| `ExportButton.tsx` | Trigger export; expose disabled/loading and accessible label. |

### 6.19 `admin-audit`

Read-only backend audit records if required.

**Pages:** `AuditLogsPage.tsx`.

| Component file | Responsibility |
|---|---|
| `AuditLogTable.tsx` | Render audit log records with accessible headers, loading/empty/error and relevant pagination. |
| `AuditLogFilters.tsx` | Present or control audit log filters within this feature; receive typed props and emit relevant actions. |
| `AuditLogDetailDialog.tsx` | Confirm or present audit log detail; manage focus and pending/error state. |

### 6.20 `admin-settings`

Confirmed store configuration and mandatory release MFA.

**Pages:** `AdminSettingsPage.tsx`, `AdminSecurityPage.tsx`.

| Component file | Responsibility |
|---|---|
| `StoreSettingsForm.tsx` | Collect and validate store settings input; submit through feature mutation; show field/server errors. |
| `ChangePasswordForm.tsx` | Collect and validate change password input; submit through feature mutation; show field/server errors. |
| `MfaSetupPanel.tsx` | Present or control mfa setup panel within this feature; receive typed props and emit relevant actions. |

### 6.21 `delivery`

Assigned tasks only; delivery attempts and cash status.

**Pages:** `AssignedDeliveriesPage.tsx`, `DeliveryDetailPage.tsx`.

| Component file | Responsibility |
|---|---|
| `DeliveryTaskCard.tsx` | Present or control delivery task card within this feature; receive typed props and emit relevant actions. |
| `DeliveryAddressPanel.tsx` | Present or control delivery address panel within this feature; receive typed props and emit relevant actions. |
| `CodAmountPanel.tsx` | Present or control cod amount panel within this feature; receive typed props and emit relevant actions. |
| `DeliveryActionPanel.tsx` | Present or control delivery action panel within this feature; receive typed props and emit relevant actions. |
| `FailedAttemptForm.tsx` | Collect and validate failed attempt input; submit through feature mutation; show field/server errors. |
| `CashCollectionForm.tsx` | Collect and validate cash collection input; submit through feature mutation; show field/server errors. |
| `ReturnToStorePanel.tsx` | Present or control return to store panel within this feature; receive typed props and emit relevant actions. |

### 6.22 `info`

Approved business content; no invented policy commitments.

**Pages:** `AboutPage.tsx`, `ContactPage.tsx`, `WarrantyPage.tsx`, `DeliveryPolicyPage.tsx`, `ReturnPolicyPage.tsx`, `PrivacyPage.tsx`, `TermsPage.tsx`.

| Component file | Responsibility |
|---|---|
| `PolicyContent.tsx` | Present or control policy content within this feature; receive typed props and emit relevant actions. |
| `ContactDetails.tsx` | Present or control contact details within this feature; receive typed props and emit relevant actions. |

## 7. Route and access manifest

These are proposed frontend URLs, not backend endpoints. Validate the final role/capability matrix against backend policy. Unknown role codes fail closed; no frontend-only security.

| Access | Route | Page |
|---|---|---|
| Public | `/` | HomePage |
| Public | `/products` | ProductListPage |
| Public | `/products/:slug` | ProductDetailPage |
| Public | `/compare` | ComparePage |
| Guest | `/login`, `/register` | LoginPage, RegisterPage |
| Public recovery | `/forgot-password`, `/reset-password` | ForgotPasswordPage, ResetPasswordPage |
| Customer | `/verify-phone` | VerifyPhonePage |
| Customer | `/cart` | CartPage |
| Verified customer | `/checkout` | CheckoutPage |
| Customer, own order | `/order-success/:id` | OrderSuccessPage |
| Customer | `/account/profile`, `/account/addresses` | ProfilePage, AddressesPage |
| Customer | `/account/orders`, `/account/orders/:id` | MyOrdersPage, OrderDetailPage |
| Customer | `/account/returns`, `/account/returns/new/:orderId`, `/account/returns/:id` | MyReturnsPage, ReturnRequestPage, ReturnDetailPage |
| Public | `/about`, `/contact`, `/warranty` | AboutPage, ContactPage, WarrantyPage |
| Public | `/policies/delivery`, `/policies/returns`, `/policies/privacy`, `/policies/terms` | Respective policy pages |
| Admin | `/admin` | AdminDashboardPage |
| Admin | `/admin/products`, `/admin/products/new`, `/admin/products/:id/edit`, `/admin/brands` | Product/brand pages |
| Admin | `/admin/inventory`, `/admin/inventory/serials`, `/admin/inventory/movements` | Stock management pages |
| Admin | `/admin/orders`, `/admin/orders/:id` | Admin order pages |
| Admin | `/admin/deliveries`, `/admin/delivery-charges` | Admin delivery pages |
| Admin | `/admin/customers`, `/admin/customers/:id`, `/admin/staff` | Account management pages |
| Admin | `/admin/returns`, `/admin/returns/:id`, `/admin/refunds` | Return/refund pages |
| Admin | `/admin/reports`, `/admin/audit`, `/admin/settings`, `/admin/security` | Reports, audit and settings pages |
| Delivery | `/delivery`, `/delivery/:id` | Assigned deliveries and details |
| All | unmatched route | NotFoundPage |

Preserve safe internal destination after login; reject external redirects. Do not mount protected data queries before session resolution. Redirect role mismatches to 403 or the user's authorized landing page. Configure production server history fallback for frontend routes, never for `/api` or missing asset files.

## 8. Frontend validation specification

### 8.1 Layered strategy

1. Native semantics: proper input types, labels, autocomplete and inputMode; do not rely on browser validation alone.
2. Zod schemas + React Hook Form: validate on blur and submit, revalidate changed erroneous inputs. Trim appropriate text, preserve passwords exactly, distinguish empty numeric fields from zero. Display per-field errors and summary; focus first invalid field on submission.
3. Cross-field checks: passwords match, minimum/maximum filters, required reason and dependent fields, return quantities, role-specific fields.
4. Backend validation: recheck all submitted values, authorization, race-sensitive constraints and business decisions. Map server field errors to known form fields; show unknown errors at form level.
5. Never trust local state, DOM values, computed totals, verification flags or user-controlled IDs as authority.

The limits below are proposed UI defaults unless a business rule was explicitly approved. Align every bound with the backend contract before activating it. If the contract is unknown, do not invent restrictive validation that rejects legitimate data.

| Form/field | Frontend validation and UX | Backend authority |
|---|---|---|
| Customer name | Required, Unicode text, trim edges, allow spaces/hyphens/apostrophes; proposed 1–100 chars | Accepted length and content |
| Email | Required where specified, email syntax; trim; avoid provider-specific restrictions | Uniqueness, ownership and verification |
| Password creation | Proposed 12–128 characters, allow paste and password managers; no silent truncation; confirmation matches | Actual password policy, compromised-password checks if supported |
| Login password | Nonempty, do not enforce new registration rules on existing accounts | Credentials and rate limits |
| Sri Lankan mobile | Accept supported local `07XXXXXXXX` and international `+947XXXXXXXX` forms; normalize to E.164; do not infer carrier or ownership | Actual valid numbers, uniqueness and verification |
| OTP | Proposed six ASCII digits; paste supported, use `autocomplete="one-time-code"`; countdown derived from server timestamps | Approved length, expiry, resend cooldown, attempt limit, lockout |
| Recovery | Generic success response even for unknown email; reset token handled transiently, new password confirmed | Token validity, reuse and revocation |
| Address | Required recipient, phone, district, locality and address line as contract specifies; optional second line; support Unicode | District ID, serviceability and address rules |
| Postal code | Optional or required per contract; five ASCII digits for Sri Lankan postcodes if applicable; preserve leading zeros | Address/postcode acceptance |
| Catalogue filters | Valid enums/IDs; nonnegative finite price bounds; min <= max; whitelist sort; positive page | Supported facets, bounds and max page size |
| Cart quantity | Positive integer, no fractions/NaN; show server availability and limit, no optimistic guarantee | Real availability, purchase limits and cart ownership |
| Comparison | Unique product IDs, proposed maximum 3; clear removed/unavailable items | Public product visibility |
| Checkout | Signed in, verified phone, valid owned address, nonempty cart, explicit COD review | Current quote, stock, verification, fee and idempotency |
| Order cancellation | Confirmation; reason where required; show only actions backend allows | Allowed status transition and reservation release |
| Return request | Select eligible line items, integer quantity <= remaining eligible quantity, required reason per contract | Return window, ownership, serial/item eligibility, refund |
| Product name/model | Required trimmed text, proposed max 200 chars; avoid HTML rendering | Unique keys, slug generation, accepted lengths |
| Product price | Nonnegative decimal with max 2 fractional digits if contract uses LKR cents; do not calculate authoritative totals with floating-point | Currency precision, taxes, min/max and pricing |
| Laptop specifications | Required configured brand, CPU, RAM/storage/display fields; positive values where numeric; use controlled units/enums | Supported specification model and valid relations |
| Product images | Proposed JPEG/PNG/WebP, <= 5 MB per image, <= 8 images; preview/revoke blob URLs; alt text | Actual MIME/magic bytes, safe upload, size/count, storage ACL |
| Stock adjustment | Nonzero integer delta, mandatory reason, explicit confirmation | Prevent negative stock or invalid reservation balance; concurrency |
| Serial number | Required, trim; no arbitrary case normalization without contract; detect duplicate rows within form | Unique serial, product relation and stock state |
| Ship order | Display required serial assignments; confirm shipment, no repeated submit | Stock deduction, valid serials and allowed transition |
| District fee | Valid district ID, decimal >= 0, max two fractional digits if supported | Fee rules and quote version |
| Staff account | Required identity fields and valid permitted role choices | Role assignment authority and uniqueness |
| Delivery attempt | Required outcome and failure reason where applicable; show recorded count | Atomic attempt count; after third failure return and inspection |
| COD collection | Display server amount read-only; validate confirmation and permitted method/status | Cash collection amount, reconciliation and transition |
| Inspection | Required outcome, reason and notes where contract requires | Restock eligibility and return lifecycle |
| Refund | Display server-calculated eligible amount; if adjustable, proposed 0 < amount <= eligible amount | Refund entitlement, delivery fee policy, duplicate prevention |
| Reports | Start <= end; valid dates and supported report filters; proposed bounded range | Permission and report range limits |
| MFA | Accessible setup and challenge; recovery-code display only when provided by server; no logging/persistence | Enrollment, secrets, challenge verification and recovery |

### 8.2 Example reusable schema (illustrative)

```ts
import { z } from 'zod';

export const phoneSchema = z.string().trim()
  .regex(/^(?:07\d{8}|\+947\d{8})$/, 'Enter a valid Sri Lankan mobile number')
  .transform(value => value.startsWith('0') ? '+94' + value.slice(1) : value);

export const cartQuantitySchema = z.number().int().positive();
export const passwordSchema = z.string().min(12).max(128); // proposed: match backend
export const registerSchema = z.object({
  name: z.string().trim().min(1).max(100),
  email: z.string().trim().email(),
  phone: phoneSchema,
  password: passwordSchema,
  confirmPassword: z.string(),
}).refine(v => v.password === v.confirmPassword, {
  path: ['confirmPassword'], message: 'Passwords do not match',
});
```

Do not send `confirmPassword` unless contract requires it. No form data containing passwords, OTPs or recovery tokens in browser persistence, telemetry, console logs or URL parameters. If backend sends reset token in a link, consume it according to contract and scrub from URL as early as feasible; apply strict referrer policy and avoid third-party resources on recovery pages.

## 9. API integration and error handling

### 9.1 API contract checklist

Populate `docs/api-contract.md` with actual method, path, request fields, response fields, error codes, roles, pagination semantics, query parameters, idempotency support and status enum for each operation. Do not implement guessed endpoint paths as production contracts. Operations required:

| Feature | Backend capabilities to confirm |
|---|---|
| Auth | Session/current user, registration, login, logout, refresh if supported, recovery, OTP send/verify, MFA |
| Catalogue | List/search, facets, product details, brands, featured items |
| Cart | Get cart, add/update/remove item, clear if allowed |
| Checkout | Address, district fee/quote, validate cart, create COD order, resolve duplicate submission |
| Orders | List own orders, detail, tracking, cancellation |
| Returns | Eligibility, create request, list/detail, refund status |
| Admin products | Create/update/deactivate, brand management, image upload |
| Inventory | Stock list/movements, adjustments, serial registration/assignment |
| Admin orders | Confirm/cancel/ship; allowed actions and reservation metadata |
| Delivery | Assign, list assigned tasks, update status/attempt, record cash collection and return-to-store |
| Admin returns | Review, receive, inspect, refund |
| Admin customers/staff | Authorized list/detail/account and role actions |
| Reports/audit/settings | Approved reports, audit search, district fees and configuration |

### 9.2 HTTP client

- One Axios instance; base URL from validated public `VITE_API_BASE_URL` or same-origin `/api` proxy. Proposed 15-second default timeout, longer explicit timeout for large uploads. Abort requests via AbortSignal supplied by query hooks.
- Use HTTPS. Configure `withCredentials` only if cookie/session contract requires it; allow explicit trusted origins on backend, never wildcard with credentials.
- Authentication transport must follow approved backend design. Prefer short-lived access token in memory and HttpOnly, Secure refresh cookie with appropriate SameSite and CSRF protection if supported. Do not choose localStorage as default token storage. If backend cannot support refresh, implement re-login on expiry rather than inventing refresh endpoints.
- Single-flight refresh: at most one refresh request at a time, queue eligible requests, retry once after success, prevent interceptor loops, reject queued requests on failure. Do not blindly replay non-idempotent mutations; require documented server guarantee or idempotency key.
- Logout/account change: abort queries, clear private cache and user state, revoke session server-side, reset UI. Prevent late responses populating another account's cache. Broadcast logout across tabs without sending credentials (optional).
- Use request correlation ID if supported. Redact sensitive request/response information in logs. Never render raw backend exceptions or stack traces.

### 9.3 Error mapping

| Result | UI action |
|---|---|
| 400 / 422 | Map documented validation errors to fields; show actionable summary |
| 401 | Refresh once if supported/eligible, otherwise expire session and sign in |
| 403 | Permission-denied view or verification-required action if code explicitly identifies it |
| 404 | Not found; removed product/record state |
| 409 | Refresh stock, cart, quote or record version; show conflict and request review |
| 429 | Respect Retry-After where provided; disable repeated submission/resend |
| 5xx | Safe error state, request ID if available, limited retry for reads |
| Network failure | Offline/connection message; preserve safe form inputs; retry manually |
| Ambiguous mutation timeout | Do not assume success/failure; reconcile server state before another write |
| Aborted request | No user-facing error toast for intentional cancellation |

Provide a global error boundary for rendering errors, route error views for loaders, feature-level inline errors for data failures, and field-level messages for validation. Toasts supplement rather than replace inline feedback. Do not toast each polling failure.

## 10. Cache architecture and invalidation

### 10.1 Proposed TanStack Query policies

`staleTime` is freshness duration, `gcTime` is inactive in-memory retention, not a guarantee of current stock or authorization. Values are starting points and should be measured. Private data is never persisted to browser disk by the query client.

| Resource | staleTime | gcTime | Refresh/invalidation |
|---|---:|---:|---|
| Public product list | 60s | 10 min | Filter-key changes, focus/reconnect if stale; invalidate after relevant admin writes in same client |
| Public product detail | 30s | 5 min | Focus/reconnect; invalidate on relevant product/stock changes |
| Brands/facets | 5 min | 20 min | Invalidate on catalogue changes |
| Product availability | 0s | 1 min | Revalidate on cart/checkout entry and before write (server atomic check) |
| Current user/session | 0s | 5 min | Bootstrap and after auth/profile/verification changes; no persistence |
| Cart | 0s | 5 min | Revalidate on mount/focus and after every cart mutation |
| Address list | 60s | 5 min | Invalidate after address mutations |
| Checkout quote | 0s | 1 min | On address/cart/quantity change; check expiry before submission |
| Customer order list | 30s | 5 min | Invalidate after order/cancel/return mutation |
| Active order tracking | 0s | 5 min | Poll every 30s only while visible and nonterminal; stop at terminal state |
| Customer returns | 15s | 5 min | Invalidate after request or relevant action |
| Admin products | 30s | 5 min | Invalidate on create/update/deactivate/upload |
| Admin inventory/serials | 0s | 2 min | Refetch after adjustment, assignment, shipment, inspection |
| Admin order queues | 0s | 2 min | Visible polling 30s if needed; mutation invalidation |
| Delivery assignments | 0s | 2 min | Visible polling 30s; refresh after update/attempt/collection |
| District fee configuration | 60s | 5 min | Invalidate on update; quote always revalidated |
| Admin dashboard/reports | 60s | 5 min | Invalidate related summaries or manual refresh |
| Audit log | 30s | 2 min | Authorized query only; manual refresh |

### 10.2 Cache keys and defaults

```ts
import { QueryClient } from '@tanstack/react-query';

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      gcTime: 5 * 60_000,
      refetchOnWindowFocus: true,
      refetchOnReconnect: true,
      retry: (failureCount, error) => {
        // Implement isRetryableReadError using normalized network/HTTP errors.
        return failureCount < 2 && isRetryableReadError(error);
      },
    },
    mutations: { retry: false },
  },
});

// Illustrative key shapes; scope private queries by current session identity.
const keys = {
  products: ['catalogue', 'products'] as const,
  list: (filters: object) => ['catalogue', 'products', 'list', filters] as const,
  detail: (id: string) => ['catalogue', 'products', 'detail', id] as const,
  cart: (userId: string) => ['private', userId, 'cart'] as const,
  orders: (userId: string) => ['private', userId, 'orders'] as const,
  adminInventory: (userId: string) => ['private', userId, 'admin', 'inventory'] as const,
};
```

Example is architectural pseudocode: import/implement `isRetryableReadError` from `apiError.ts`; classify network and transient server errors, exclude 4xx/auth errors and cancellation. Use backoff with jitter and honor server rate limits where supported. Canonicalize filter keys (sort arrays where ordering has no meaning, omit defaults consistently). Use `placeholderData` for same-user pagination if helpful; never display a previous user's data while loading.

### 10.3 Invalidation matrix

| Successful mutation | Invalidate/refetch |
|---|---|
| Login/logout/account switch | Reset old private data; bootstrap new session |
| Verify phone | Current user, verification guard and checkout eligibility |
| Product edit/deactivation | Public catalogue/details/facets and admin product list |
| Cart add/update/remove | Cart, quote, relevant availability |
| Address create/update/delete | Addresses, selected address validity, checkout quote |
| Order creation | Cart, own orders/detail, quote, catalogue availability, inventory summaries where authorized |
| Order confirmation/cancellation | Order detail/list, reservation/availability, inventory/dashboard |
| Shipment | Order, stock, serial assignments, delivery queue, reports |
| District fee change | Admin fee list, quote keys |
| Delivery attempt/outcome/cash | Assigned tasks, order tracking, delivery queue, dashboard |
| Return/inspection/refund | Return detail/list, order details, inventory and reports as appropriate |

Query invalidation affects only the current frontend instance. It does not synchronize every user/browser. Fresh reads, server validation and bounded polling handle cross-client changes; SSE/WebSocket events are future optimizations only if backend supports them. Never rely on client polling for reservation expiry or stock correctness.

### 10.4 Browser, CDN and storage policy

- Fingerprinted JS/CSS and versioned public images: `Cache-Control: public, max-age=31536000, immutable` when content truly changes URL on update.
- HTML app shell: revalidate (`no-cache`) or short-lived hosting policy so deployments load current assets. Keep previous assets available through rollout to avoid broken old tabs.
- Public catalogue HTTP caching only with backend-approved cache headers, variant keys and no customer-specific content; use ETag/conditional GET where supported. Start conservatively, measure before enabling shared caching.
- Auth, cart, checkout, order, admin and delivery responses: backend should use `Cache-Control: no-store`; CDN bypass authenticated/private API traffic. Avoid private data in service workers, Cache Storage, IndexedDB or localStorage. In-memory query caching remains scoped to session and cleared on logout.
- localStorage permitted only for harmless preferences and optionally public comparison product IDs (versioned, validated, limited). sessionStorage is not a secure secret store either.
- No service worker/offline transaction queue in V1. Offline page indicates unavailable network; never silently queue COD orders or inventory updates.

## 11. Performance and optimization

| Area | Implementation |
|---|---|
| Route bundles | Lazy import admin, delivery, reports and heavy route modules; separate feature chunks where useful; meaningful Suspense skeleton |
| Images | AVIF/WebP when available, `srcset`/`sizes`, explicit dimensions/aspect ratio, compressed thumbnails; lazy load below fold; prioritize only LCP hero/product image |
| Fonts | Local licensed WOFF2 Inter subset, `font-display: swap`; preload only critical font if measurements justify it |
| Search | Debounce around 300 ms; cancel outdated requests; store filters in URL; do not fetch on every keystroke |
| Data | Backend filtering/sorting/pagination; proposed 24 catalogue items and 20 admin rows/page, respect backend limits |
| Prefetch | Next page or likely product route on deliberate intent, only if connection/data budget permits; avoid prefetching all products or private data |
| Rendering | Stable keys, small component boundaries, selector subscriptions; memoize only measured expensive work |
| Tables | Pagination first; virtualization only if large datasets justify it and accessibility remains intact |
| Mutations | Disable repeated submissions; optimistic UI only for safely reversible actions with rollback; no optimistic stock, order, cash or refund success |
| Charts | Lazy load chart library, render bounded aggregate series; use table/text alternative |
| Network | Avoid waterfalls when independent requests can run in parallel; combine data with backend contracts, not arbitrary extra requests |
| Build | Production minification, tree shaking, compression at host, bundle analysis in CI; avoid giant icon imports and duplicate libraries |
| Runtime | Clean effects, subscriptions, intervals and object URLs; abort stale work; no infinite polling |
| SEO | Unique page title/description, canonical URLs and accurate public metadata; sitemap only for public pages, noindex private routes; consider prerender/SSR if indexing needs demand it |

Performance targets (proposed budgets, not measured results): p75 LCP <= 2.5s, INP <= 200ms, CLS <= 0.1; initial storefront JS target <= 250 KiB gzip excluding images/fonts, route chunks measured separately; Lighthouse mobile performance target >= 90 on representative test conditions, accessibility automated score target >= 95 with manual review. Establish baselines, test throttled mid-range mobile and actual Sri Lankan network conditions; optimize based on traces. These targets are not guarantees and may be adjusted with evidence.

## 12. Authentication, security and privacy

| Threat | Frontend responsibility / backend dependency |
|---|---|
| XSS | React escaped text; no `dangerouslySetInnerHTML` for untrusted data. Sanitize approved rich HTML with maintained sanitizer if absolutely necessary. Avoid unsafe URL schemes. |
| CSRF | If cookie-authenticated writes are used, backend enforces CSRF controls and origin checks; client sends approved CSRF header/token. SameSite alone is not the entire defense. |
| Broken access control | UI hides unauthorized actions, backend checks all roles, object ownership and assignments. Test direct URLs and forged IDs. |
| Secrets | All `VITE_` vars are public. Never include database credentials, JWT signing keys, SMS/email keys or private cloud keys. |
| Session theft | HTTPS, secure cookie contract, no token persistence by default; logout clears caches; handle expiry centrally. |
| Duplicate transactions | Pending button state + backend idempotency and reconciliation; use same key for retry of the same intent if supported. |
| Sensitive data exposure | Minimal display/collection; no PII in telemetry, URLs or screenshots; redact customer details in staff views as appropriate. |
| Unsafe uploads | Type/size UI checks, server content validation and access controls, no execution of uploads, restrict image domains. |
| Clickjacking | Hosting CSP `frame-ancestors` policy or equivalent header; test actual deployment. |
| Dependency compromise | Lockfile, review updates, dependency scans, no random unreviewed scripts. |
| Admin compromise | MFA before public release; enforce on backend, not just frontend. No shared hardcoded admin account. |

Hosting security headers: configure CSP with explicit resource origins, `object-src 'none'`, `base-uri 'self'`, appropriate `frame-ancestors`, `X-Content-Type-Options: nosniff`, strict referrer policy and HSTS after HTTPS deployment is confirmed. CSP must be tested with production libraries and API origins; do not copy an untested blanket policy. Configure permissions policy to disable unnecessary device access. Source maps should not reveal secrets (none should exist in source); restrict distribution if operationally appropriate. Use an environment-separated API for development/testing; never connect mocks or destructive E2E to production.

## 13. Business workflow UI behavior

### 13.1 Checkout

- Public visitor clicks Add to Cart -> login -> return to safe product route; do not create guest cart. Acknowledge intended action and require deliberate submission if not automatically resuming under a confirmed design.
- Authenticated user enters cart; fetch actual cart and availability. Checkout guard checks session and phone verification status from server.
- Verify phone: show masked number, accessible OTP input, resend countdown derived from server, errors, and re-check session after success. Do not invent security setting numbers; use approved backend configuration.
- Select owned address/district; request server quote. Display tax-inclusive item totals, delivery fee and total COD amount returned by server. No discount row in V1.
- Place order with valid quote/version and idempotency support if contract provides them. Keep submission locked while pending. On price/stock/fee conflict, refresh and require user review before resubmission.
- Success route displays only confirmed backend order record, not speculative local state. Show reservation status/expiry when supplied. Client countdown is informational; re-fetch when it expires.

### 13.2 Inventory/order admin

- Show physical, reserved and available quantities from backend. Explain their meanings and never decrement physical stock in UI on mere order confirmation. Show stale/error states rather than misleading zeros.
- Confirmed reservation remains until shipment/cancellation. Serial assignment is recorded before shipment. Shipment dialog summarizes selected serials and quantities, then backend validates and deducts stock atomically.
- Expired unconfirmed orders are automatically cancelled by backend. UI reflects that event after refresh. Do not implement scheduled cancellation via browser timer.
- Show backend-allowed actions, not guessed enum transitions. Concurrent record changes produce conflict UI and refresh.

### 13.3 Delivery/returns

- Delivery staff view assigned tasks only, mobile-first with large touch targets and necessary recipient/contact data. Show COD amount from backend; distinguish collected from merely delivered where contract does.
- Failure form records reason/outcome; after third recorded failure, show return-to-store instructions and inspection pending as backend reports. Do not restock until inspection outcome permits it.
- Customer return selection uses eligible line IDs and remaining quantities; partial eligible laptop returns supported. Admin inspection uses authorized serial records. Display server-computed refund including original delivery fee when applicable for an eligible full seller-fault return. Do not independently infer entitlement or automatically approve refunds.
- Do not add maps/live GPS, chat, wishlist, recommendations, coupons, online payment, multi-vendor support or push notifications as new V1 features without approval. Audit/report/staff functions in this blueprint are proposed scope items pending SRS confirmation.

## 14. UX state matrix

| Surface | Loading | Empty | Error / edge |
|---|---|---|---|
| Catalogue | Product card skeletons | No matching laptops; clear filters | Retry; preserve filters |
| Detail | Gallery/text skeleton | Removed or unavailable product | 404 or stock alert; disable add when unavailable |
| Compare | Comparison cell skeleton | Select laptops | Removed product prompt; allow removal |
| Cart | Item/summary skeleton | Browse products CTA | Quantity/stock conflict and refresh |
| Checkout | Address/quote skeleton | No address; create address | Invalid quote/verification; prevent submission |
| Orders/returns | List skeleton | No orders/returns | Retry and safe navigation |
| Admin tables | Row skeleton | No records or filter results | Retry; preserve filters; no misleading empty results |
| Delivery | Task skeleton | No assigned deliveries | Retry; no offline write queue |
| Reports | Chart/table skeleton | No data for period | Retry; no fake metrics |
| Authentication | Pending control | Not applicable | Generic credential/recovery failure; field feedback |

Maintain focus during updates; use `aria-busy`, polite status announcements for result counts and nonurgent feedback, alerts for urgent errors. Do not make skeletons focusable. Use dialogs with focus trap and restoration, visible focus rings, Escape where appropriate, semantic heading order, table headers, alt text, and readable error messages. On mobile comparison tables, allow contained horizontal scrolling with clear instructions. Respect browser zoom at 200% and reflow checks at 320 CSS pixels.

## 15. Configuration and commands

`.env.example` (all values public):

```dotenv
VITE_API_BASE_URL=/api
VITE_APP_NAME=LapTopHub
VITE_ENABLE_MOCKS=false
```

Validate environment variables in `shared/config/env.ts`; fail clearly for invalid base URLs. Mock worker may run only in explicitly enabled development mode; production build must not activate it. Use separate development, staging and production API origins at build/deployment time. Set production CSP/connect-src accordingly. No real credentials in fixtures or example configs.

Suggested package scripts (configure actual tools before running):

```json
{
  "scripts": {
    "dev": "vite",
    "build": "tsc -b && vite build",
    "preview": "vite preview",
    "typecheck": "tsc -b --pretty false",
    "lint": "eslint .",
    "format": "prettier --write .",
    "format:check": "prettier --check .",
    "test": "vitest run",
    "test:watch": "vitest",
    "test:coverage": "vitest run --coverage",
    "test:e2e": "playwright test"
  }
}
```

Use `npm ci` in CI, `npm run dev` locally, `npm run build` for production artifact (`dist/`). `vite preview` is a local preview, not the production web server. Keep lockfile committed and document required Node/npm versions after verification.

## 16. Testing strategy and acceptance cases

| Level | Scope |
|---|---|
| Unit | Zod edge cases, phone normalization, currency formatting, date/timezone, safe redirects, URL filter parsing, error mapping, query key factories |
| Component | Forms, errors, keyboard navigation, focus restoration, loading/empty states, pagination, status badges, button pending state |
| Integration (MSW) | Query cancellation, auth refresh coordination if supported, cart/quote invalidation, server field errors, conflicting versions, no stale private cache |
| E2E | Full customer COD path, admin inventory/serial shipment, delivery attempt lifecycle, returns, role/ownership failures |
| Accessibility | axe plus manual keyboard, screen reader spot checks, zoom, contrast and mobile controls |
| Performance | Build-size budgets, Lighthouse, Web Vitals, slow mobile network and large paginated catalogue |
| Security | Direct route/ID attempts, expired session, logout/account switch, XSS-safe rendering, CSRF/CORS contract, no leaked secrets or cached private responses |

Mandatory behavior cases:

- [ ] Public browsing and product comparison work without authentication; guest cannot add to cart.
- [ ] Unverified customer cannot checkout; valid OTP unlocks checkout only after server verification; resend/attempt limits obey server.
- [ ] COD quote uses current district fee and tax-inclusive prices; changed quote requires review.
- [ ] Concurrent purchase of last item shows stock conflict correctly; no duplicate order on double click or ambiguous network failure.
- [ ] Unconfirmed expiry, confirmation, cancellation and shipment reflect backend reservation rules.
- [ ] Serial assignment required before shipment; backend rejects duplicate assignment.
- [ ] Unauthorized role cannot access direct admin route or API; delivery staff cannot access unassigned task.
- [ ] Third failed delivery attempt displays return-to-store; inspection precedes any permitted restock.
- [ ] Eligible partial returns and applicable full seller-fault delivery-fee refund are reflected accurately.
- [ ] Private cache is cleared on logout/account switch; late requests cannot display previous customer data.
- [ ] Expired session, 403, 404, 409, 429, 5xx and offline cases have correct UI.
- [ ] Customer, admin and delivery layouts work on desktop, tablet and mobile; keyboard navigation and labels verified.
- [ ] No coupons, online payment or guest cart UI in V1.
- [ ] Admin MFA is enabled and enforced before public release.

Use synthetic test data and isolated test API/database. No test should write to production. CI stages: install -> lint -> formatting check -> typecheck -> unit/component tests -> build -> E2E on isolated environment -> artifact/report. Proposed coverage target 80% statements/branches for critical validation and utility modules; behavior coverage of critical workflows matters more than arbitrary global percentage.

## 17. Deployment and operations

- Development: Vite with explicit dev-only MSW until actual API contract is available; switch mock mode off for backend integration.
- Staging: production-like HTTPS, isolated API/database, seed synthetic accounts, verify routes, CORS/cookie/CSRF configuration and MFA flow.
- Production: deploy fingerprinted `dist/` assets to static hosting/CDN, configure SPA history fallback and headers, route API traffic correctly. Build from reviewed commit and reproducible lockfile. Deployment provider not selected here.
- Monitor sanitized frontend exceptions, API failure rates, real-user Web Vitals and build version. Use consent/privacy-compliant analytics only if approved; do not include customer addresses, contact numbers, OTPs, tokens or payment/order details in telemetry.
- Rollback: retain prior build and compatible assets; coordinate frontend/backend API compatibility and migrations. Test smoke flows after release; never disable security to recover from outage.

## 18. Implementation roadmap

| Phase | Work | Exit criteria |
|---|---|---|
| F00 | Confirm SRS/roles/statuses, design tokens, routes, wireframes, API gap list | Reviewed blueprint and scope |
| F01 | Vite/TS, Tailwind, routing, provider, lint, test setup | Build and CI pass |
| F02 | Shared UI, layouts, responsive tokens, accessibility | Component states verified |
| F03 | Home, catalogue, detail, compare using mock contracts | Public browsing tested |
| F04 | Auth, recovery, OTP and guards | Session and verification tests pass |
| F05 | Cart, addresses, quote, COD checkout | Conflict/idempotency scenarios verified |
| F06 | Customer account, orders and returns | Ownership and eligibility tests pass |
| F07 | Admin catalogue, inventory, order management | Reservation/serial/shipment flows verified |
| F08 | Delivery, inspection/refund, approved reports/settings | Role and lifecycle tests pass |
| F09 | Integrate actual APIs incrementally throughout F03–F08; finish contract reconciliation | No mock APIs in staging; end-to-end flows pass |
| F10 | Accessibility, performance, security, MFA, deployment | Release gate satisfied |

Each phase: define acceptance criteria, implement small vertical slices, test, review, commit and update docs. Suggested branch naming `feature/frontend-f01-foundation`, `feature/frontend-f03-catalogue`, etc. Keep main protected and merge reviewed changes. Avoid generating hundreds of empty files: implement the foundation then add feature files as needed.

## 19. Definition of done per feature

- [ ] Matches approved business policy and actual API contract.
- [ ] Responsive UI uses approved tokens and shared components.
- [ ] Client validation and backend error mapping implemented.
- [ ] Loading, empty, error and success states covered.
- [ ] Typed API adapter, query keys and mutation invalidation implemented where applicable.
- [ ] Auth/role/ownership protections tested; no secret storage or PII logs.
- [ ] Keyboard/focus/contrast and mobile usability checked.
- [ ] Tests pass, code reviewed, documentation updated, no production mock data.

## 20. Decisions, limitations and open integration questions

Approved here: six supplied palette colors and requested frontend engineering principles. Previously approved business policies are preserved. Proposed (not yet independently approved): React/TypeScript/Vite supporting stack, Inter typography, neutral extensions, single SPA, three layout families, three-product comparison limit, all route names, folder names, file inventory, cache TTLs, validation length/size defaults, responsive breakpoints, pagination, testing targets and deployment strategy. The prior project summary was available, but the complete SRS, Phase 00/01 files, backend repository and OpenAPI specification were not inspected for this blueprint. Consequently exact endpoint paths, DTOs, authentication cookie/token design, role names, status codes, OTP settings, return window, staff responsibilities and report/audit scope must be verified before integration. Do not treat proposed technical settings as approved business requirements.

This document is a planning and implementation reference, not executable frontend code. Code fragments are illustrative and have not been compiled against installed dependency versions. No tests, actual performance measurements or security audits have been performed. Begin with F00/F01, not all features simultaneously.
