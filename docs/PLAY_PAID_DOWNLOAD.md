# Google Play paid download

Orihon is a paid Android app. A customer buys it once on Google Play before
installation. The install includes automatic live-wallpaper rotation, clock
controls, the available past-date archive, Shuffle and sharing. After installation,
Orihon opens offline. It has no Orihon account or activation step.

This handoff is for a future publisher session. Orihon has no Play Console
listing. The 2 December 2026 work used public documentation and local builds.
The subsequent cutout run measured the available launch images and grain at
358,833,075 bytes before packaging. Paid storefront acceptance still needs a
signed build with approved artwork and measured Play delivery.
[Payload measurements](VERIFICATION.md#edition-candidate-batch)

## Pricing worksheet

- [Buyer-price proposals](PLAY_PRICING.csv) covers 171 individually priced
  locations where Google's public table allows purchases and no paid-download
  block applies. It also includes seven locations grouped with the United States
  in buyer help. Those seven proposals use the US anchor and leave the separate
  range fields blank. Verify how Play groups each territory and whether it uses
  the US price. [Public supported locations and ranges](https://play.google.com/supported-locations?hl=en), [paid-app availability](https://support.google.com/googleplay/answer/143779?hl=en)
- [Availability exceptions](PLAY_PRICING_EXCEPTIONS.csv) lists 73 blocked,
  unsupported or unresolved markets. It includes the public table's free-only
  Rest of the world group, unlisted areas from the UN M49 roster and the legacy
  Netherlands Antilles label from buyer help. Google currently blocks paid
  downloads and updates in Russia and Belarus, even though the general table
  still shows a buyer range for Belarus. [Russia and Belarus notice](https://support.google.com/googleplay/android-developer/answer/11950272?hl=en), [UN M49 roster](https://unstats.un.org/unsd/methodology/m49/overview/)
- The public matrix version dated 28 September 2026 puts the **₹49** and
  **US$0.99** anchors inside ranges of ₹4–₹84,000 and US$0.05–US$999.99.
  The **€0.99** target in the euro markets covered by the matrix is inside
  €0.05–€940. The **£0.39** UK target is inside £0.05–£810. Bulgaria
  uses EUR. Gibraltar has its own GBP buyer row and a separate recommendation
  based on the US anchor. Every individually priced proposal fits its published
  numeric range. Check eligible price increments and buyer display in the future
  preview. [Public supported locations and ranges](https://play.google.com/supported-locations?hl=en), [Council of the EU euro markets](https://www.consilium.europa.eu/en/policies/the-euro-facts-and-figures/)
- For other markets, begin at US$0.99. The worksheet uses US$0.79 for
  upper-middle-income economies, US$0.59 for lower-middle-income economies and
  US$0.39 for low-income economies. The income bands are based on 2025
  GNI per capita and are an affordability proxy. Convert that starting point to
  Google's buyer currency using 30 September 2026 U.S. Treasury reporting rates,
  then choose a convenient local amount. Macao uses the official pataca peg to
  the Hong Kong dollar. In EUR fallback markets that use a different local
  currency, the affordability adjustment applies. These are publisher proposals.
  [World Bank FY2027 income groups](https://datahelpdesk.worldbank.org/knowledgebase/articles/906519-world-bank-country), [U.S. Treasury reporting rates](https://fiscaldata.treasury.gov/datasets/treasury-reporting-rates-exchange/treasury-reporting-rates-of-exchange/), [Macao currency peg](https://cdn.amcm.gov.mo/uploads/attachment/2026-01/05_MFSR_202601_en_1.pdf#page=9)
- Google generates local prices from the default price, applicable taxes,
  current exchange rates and market-specific pricing patterns. The public
  table supplies the buyer currency, including USD and EUR fallbacks, and the
  numeric bounds. It does not supply an app-specific generated price. The CSV
  records tax-inclusive display where Google lists it and flags checkout tax
  verification elsewhere. Indian and UK anchors are intended as GST-inclusive
  and VAT-inclusive buyer prices. US buyers may see applicable sales tax at
  checkout. Check the publisher's separate tax responsibilities with its
  payments profile and advisers. [Google pricing and rounding](https://support.google.com/googleplay/android-developer/answer/6334373?hl=en), [buyer currencies](https://support.google.com/googleplay/android-developer/answer/1169947?hl=en), [tax display and remittance](https://support.google.com/googleplay/android-developer/answer/138000?hl=en)

## Future publisher checklist

1. Confirm the developer account, merchant payments profile, production package
   name, support email and signing setup. Resolve the independent
   [production gates](RELEASE_GATES.md) before submission.
2. Configure the listing as a **paid app** from the first release. Google does
   not allow an app that has been offered for free to become paid under the same
   package name. Enter a default price in the publisher's required currency.
   Use the worksheet to plan overrides. Keep country prices in Play pricing
   fields and out of app copy and screenshots. [Google app pricing setup](https://support.google.com/googleplay/android-developer/answer/6334373?hl=en)
3. Confirm eligible countries and any grouped territories. Check the
   exception worksheet against current Google notices and the
   production country picker. Set launch countries explicitly and verify when a
   testing track inherits production availability. [Country targeting](https://support.google.com/googleplay/android-developer/answer/7550024?hl=en)
4. Review the local price preview before submission. Record the exact buyer
   currency, price, tax-display treatment, applicable fallback and observed
   checkout total for each verified market. Check the four anchor decisions
   first, then overrides, grouped territories and low-price increments. If
   bounds have changed, use the closest permitted amount and record the change.
   Keep Google's previews and checkout evidence dated.
5. Complete the privacy policy URL, Data safety, content rating, target audience
   and required test-track declarations against the signed build. Prepare the
   approved listing assets and the release AAB only once the release gates pass.
   [Google release setup](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en)
6. Use an internal test to verify signing, install and update delivery, and
   offline startup of the Play-delivered build. Internal testers can install
   paid apps for free, so use a future chargeable Play release and eligible
   buyer account for payment evidence. [Google testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

## Purchase, reinstall and refund acceptance

| Verify on a future Play release | Expected behavior |
|---|---|
| New eligible buyer views the listing and pays | Play displays the local price, completes checkout, records the purchase and offers installation. Record cancellation or declined payment behavior in the storefront separately. |
| First launch after Play installation, with radios off | Orihon opens its welcome. Skipping or completing setup stores the choice locally and all installed features work. |
| Purchase account reinstalls or installs on another compatible device | Play lets the same Google account reinstall the available purchased app without paying again. The eligible market and device still need to support delivery. A fresh Orihon install shows welcome and starts with fresh local settings and history. |
| A different account without a prior purchase views the storefront | Verify Play's offer and access under that account, including any account-sharing rules applicable to the test. |
| Approved refund or order cancellation | Verify the order status and download or reinstall availability in Play. Orihon runs offline after install and does not poll for refunds or make an in-app revocation decision. |
| Update from a paid installation | Play delivers the signed update and install-time assets. Verify local settings, onboarding and Year Book survive an ordinary update. |

Google manages store accounts, receipts, payment, redownload and refund
handling. Orihon keeps settings, onboarding and history on the phone. Android
backup is disabled, so clearing app data or uninstalling clears that state.
Local emulator results establish the behavior of the installed app. Store
payment, delivery, buyer pricing and refund evidence remain pending.
[Google reinstall guidance](https://support.google.com/googleplay/answer/113410?hl=en),
[Google refunds](https://support.google.com/googleplay/answer/15574908?hl=en)
