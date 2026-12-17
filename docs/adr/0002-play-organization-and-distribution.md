# ADR-0002: Google Play Organization Account & Distribution Requirements (`P0-T8` Research)

**Status:** Approved as Phase 0 baseline record (developer-approved 2026-12-17; execution pending Play org/D-U-N-S action)  
**Date:** 2026-12-17  
**Task:** `P0-T8` (Publication and legal — official requirements record)

## Question

What Play Console account type, verification artifacts, and policy declarations are required to publish a non-custodial cryptocurrency software wallet?

## Evidence

From official Google Play Console policy and support documentation:

1. **Organization Account Mandatory:** Google Play requires an **Organization developer account** (not a Personal account) for apps providing financial products and services, explicitly including **cryptocurrency software wallets**. Account type cannot be changed after verification.
2. **D-U-N-S Number Required:** Verifying a Google Play Organization account requires a free 9-digit **D-U-N-S number** from Dun & Bradstreet. Processing can take up to **30 days**, and the legal business name and address must match the Google payments profile identically.
3. **Financial Features Declaration:** Cryptocurrency wallet apps must complete the **Financial Features Declaration** form (`App content` > `Financial features`) in Play Console.
4. **Regional Compliance:** Target countries may impose local licensing or disclosure requirements (e.g., MiCA / FinCEN / local non-custodial guidance) that must be reviewed per target jurisdiction.

## Decision

Record these requirements as a blocking prerequisite for Phase 15 Play Store release. **Developer action is required** to:
1. Decide whether to register an Organization Google Play account and initiate the D-U-N-S application early.
2. Define the initial list of target distribution countries.
3. Obtain legal review for non-custodial wallet disclosures in those countries.

## Fallback

Use GitHub Releases / direct APK distribution for internal `dev` testnet builds (Gate G0/G1) until organization verification and legal review are complete.
