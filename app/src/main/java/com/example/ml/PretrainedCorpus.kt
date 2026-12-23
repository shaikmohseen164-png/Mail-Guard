package com.example.ml

/**
 * Curated, balanced email datasets:
 *  - trainingEmails: used exclusively to fit the baseline Multinomial Naive Bayes model.
 *  - validationEmails: held-out labeled emails used to compute honest Precision, Recall, F1, and Confusion Matrix.
 *  - incomingInbox: realistic stream shown in the Inbox tab with varied difficulty and borderline cases.
 *  - scanPresets: quick realistic samples for testing in the Live Scanner.
 */
object PretrainedCorpus {

    val trainingEmails: List<LabeledEmail> = listOf(
        // === SPAM TRAINING (30) ===
        LabeledEmail("alerts@paypal-verify-secure.xyz", "URGENT: Your account has been suspended!", "Dear customer, unusual sign-in detected. Verify your account immediately within 24 hours or your balance will be locked. Click http://bit.ly/3xVerifyNow to confirm your password.", true, "Phishing"),
        LabeledEmail("claim@mega-lottery-win.top", "CONGRATULATIONS! You Won $1,000,000 Cash Prize!!!", "Winner notification! You have been selected for our grand sweepstakes payout of $1,000,000 USD. Send your bank details and wire transfer fee of $49 to claim your prize today!", true, "Lottery"),
        LabeledEmail("airdrop@binance-bonus-claim.click", "Free 2.5 BTC Crypto Giveaway — Ends in 1 Hour!", "Double your ETH and BTC instantly! Connect your wallet and enter your seed phrase at http://192.42.118.9/claim for guaranteed 300% APY return. Limited spots act now!", true, "Crypto Scam"),
        LabeledEmail("billing@amazon-order-refund.gq", "Pending refund of $482.19 requires confirmation", "We attempted to process your refund but your card failed. Update your billing details now at http://tinyurl.com/amz-refund99 to receive your money immediately.", true, "Phishing"),
        LabeledEmail("support@rx-discount-meds.work", "Save 80% OFF prescription meds — No doctor needed", "Exclusive pharmacy discount! Cheap pills shipped discreetly overnight. Zero prescription required. Order now and receive 80% off plus bonus gift card!", true, "Pharma"),
        LabeledEmail("hr@fast-cash-remote-jobs.buzz", "Make $5,000/week working 2 hours from home!!!", "No experience needed! Urgent hiring for easy passive income. Guaranteed daily payouts via crypto or gift card. Reply with WhatsApp number and SSN to start immediately.", true, "Job Scam"),
        LabeledEmail("security@apple-id-locked88.xyz", "Action Required: Apple ID locked for suspicious login", "Someone tried accessing your iCloud from Moscow. Verify your account and enter your password within 24 hours at http://apple-verify-88.xyz/unlock to avoid deletion.", true, "Phishing"),
        LabeledEmail("delivery@dhl-parcel-fee.top", "Parcel Held: Pay $2.95 customs fee for delivery", "Your package could not be delivered due to unpaid shipping fee $2.95. Click http://bit.ly/dhl-pay-now to settle the invoice and schedule redelivery immediately.", true, "Delivery Scam"),
        LabeledEmail("offers@seo-rank-boost.click", "Guarantee #1 Google Ranking in 48 Hours", "Dear webmaster, we offer automated backlinks to explode your website traffic by 900%. Special 75% discount if you buy today! Reply now for our cheap SEO package.", true, "Marketing Spam"),
        LabeledEmail("desk@microsoft-365-renew.icu", "Final Notice: Password expires today", "Your Microsoft 365 password will expire in 3 hours. Keep your same password by signing in here: http://ms365-renew-portal.icu/login before your mailbox is purged.", true, "Phishing"),
        LabeledEmail("loans@instant-credit-approved.loan", "Pre-Approved $50,000 Cash Loan — Bad Credit OK!", "Skip the bank! Instant approval with 0% interest for 12 months. Wire processing deposit of $199 to release funds within 15 minutes. Act now limited time offer!", true, "Financial Spam"),
        LabeledEmail("treasury@irs-tax-rebate-claim.xyz", "Immediate Tax Refund Notice: $1,840 Pending", "Federal refund waiting for approval. Confirm your identity and bank routing number within 24 hours at http://tinyurl.com/tax-claim-2026 to avoid forfeiture.", true, "Phishing"),
        LabeledEmail("vip@luxury-watch-replicas.vip", "90% OFF Luxury Swiss Watches — Today Only!!!", "Exact replica timepieces at wholesale prices. Free express shipping worldwide! Buy one get one free. Order before midnight for an extra 50% discount code.", true, "Counterfeit"),
        LabeledEmail("wallet@metamask-security-sync.top", "Critical: Wallet Merge Required to Prevent Loss", "Your wallet must complete the security sync before Friday. Enter your private key or 12-word seed phrase at http://metamask-sync-99.top to protect your assets.", true, "Crypto Scam"),
        LabeledEmail("service@netflix-billing-alert.gq", "Payment Declined — Membership On Hold", "We could not authorize your last payment. Update your billing card within 24 hours at http://rb.gy/nflx-pay to avoid account suspension.", true, "Phishing"),
        LabeledEmail("promo@casino-jackpot-spins.win", "CLAIM 500 FREE SPINS + $2,000 BONUS NOW!!!", "Massive jackpot waiting for you tonight! Deposit $10 and win big instantly. Guaranteed payout straight to your wallet. Click here immediately to spin!", true, "Gambling"),
        LabeledEmail("notice@chase-fraud-alert24.xyz", "URGENT Fraud Alert: Confirm $2,400 wire transfer", "Did you authorize a $2,400 wire transfer? If not, cancel immediately by entering your login and PIN at http://185.220.101.4/chase-cancel.", true, "Phishing"),
        LabeledEmail("sales@bulk-email-blaster.work", "10 Million Verified Leads — 95% OFF Blast Deal", "Skyrocket your sales overnight with our targeted database. Unlimited SMTP sending, zero blocks, instant ROI guaranteed. Buy now with crypto and save $500!", true, "Marketing Spam"),
        LabeledEmail("rewards@costco-survey-winner.click", "You've Been Selected for a Free $500 Gift Card!", "Take a 30-second survey and claim your free $500 gift card right now! Only 3 rewards remaining today. Hurry, offer expires in 10 minutes!!!", true, "Sweepstakes"),
        LabeledEmail("invoice@geek-squad-renewal.top", "Auto-Renewal Invoice #98412 — $399.99 Charged", "Thank you for renewing your annual tech protection plan for $399.99 USD. To cancel and get an instant refund, call our toll-free desk or click http://tinyurl.com/cancel399.", true, "Fake Invoice"),
        LabeledEmail("admin@wellsfargo-auth-check.buzz", "Account Restricted — Verify Your Identity Now", "Unusual sign-in from an unrecognized device. Restore access immediately by uploading your driver license and card CVV at http://wf-auth-check.buzz.", true, "Phishing"),
        LabeledEmail("invest@ai-trading-bot-pro.vip", "Turn $250 into $12,000/month Guaranteed Profit!", "Our secret automated trading algorithm never loses. 400% monthly returns guaranteed risk-free! Join 80,000 wealthy members. Deposit BTC today to activate.", true, "Crypto Scam"),
        LabeledEmail("alert@fedex-missed-delivery.icu", "Final Attempt: Confirm Address to Avoid Return", "Courier missed you twice. Pay $1.99 redelivery fee and confirm your card details within 24 hours at http://shorturl.at/fedex99.", true, "Delivery Scam"),
        LabeledEmail("deals@cheap-flights-secret.click", "Secret Airline Glitch: $39 International Tickets!!!", "Book round-trip flights anywhere for just $39 USD! Secret error fares disappearing fast. Click immediately to reserve before airlines notice!!!", true, "Clickbait"),
        LabeledEmail("team@stripe-account-hold.xyz", "Payouts Paused: Complete Verification Form", "Your merchant payouts are suspended until you confirm your identity and banking password at http://stripe-verify-form.xyz within 12 hours.", true, "Phishing"),
        LabeledEmail("winner@iphone-giveaway-club.top", "FREE iPhone Pro Selected For Your Email!!!", "Congratulations! Your email won our weekly giveaway. Just cover $4.95 shipping fee using your credit card to claim your prize before it expires!", true, "Sweepstakes"),
        LabeledEmail("support@coinbase-withdraw-pin.gq", "Unauthorized Withdrawal of 1.2 ETH Detected", "A withdrawal request of 1.2 ETH is pending. Cancel this transfer immediately by verifying your seed phrase at http://coinbase-cancel-pin.gq.", true, "Crypto Scam"),
        LabeledEmail("marketing@weightloss-miracle.buzz", "Lose 30 Pounds in 10 Days Without Exercise!", "Doctors shocked by this overnight fat burner pill! Guaranteed results or triple your money back. Buy 3 bottles get 50% off today only!", true, "Health Spam"),
        LabeledEmail("billing@ups-customs-clearance.work", "Hold Notice: Customs Documentation Fee $3.50", "Your parcel ID #UPS-771 is held at customs. Settle the $3.50 fee right now via http://cutt.ly/ups-fee-clear to avoid package destruction.", true, "Delivery Scam"),
        LabeledEmail("claims@unclaimed-inheritance.loan", "Confidential Business Proposal — $4.5M Transfer", "Dear friend, I need a trustworthy partner to receive $4,500,000 USD unclaimed estate funds. You keep 30% commission. Send your full name and bank account number.", true, "Advance Fee"),

        // === HAM / NON-SPAM TRAINING (30) ===
        LabeledEmail("sarah.chen@company.com", "Q4 Architecture Review Meeting Notes", "Hi team, attached are the meeting notes from today's architecture review. Action items: finalize API schema by Thursday, update staging alerts, and share load test benchmarks before Friday standup.", false, "Work"),
        LabeledEmail("notifications@github.com", "[mailguard] Pull request #142 merged into main", "Alex merged pull request #142: Improve tokenizer handling for hyphenated domains. All 48 unit tests passed on CI. View the full diff in the repository.", false, "Dev"),
        LabeledEmail("receipts@stripe.com", "Your receipt from Linear #4921-8812", "Thanks for your payment. Receipt for $16.00 paid on December 18, 2026 via Visa ending in 4242. Your next billing cycle begins January 18, 2027.", false, "Receipt"),
        LabeledEmail("confirmations@delta.com", "Flight Booking Confirmation — DL408 SFO to JFK", "Your reservation is confirmed for January 12, 2027. Confirmation code: KQ8P2M. Departure at 8:15 AM PST from Terminal 2. Check-in opens 24 hours prior.", false, "Travel"),
        LabeledEmail("mike.patel@company.com", "Friday sprint standup moved to 10:30 AM", "Hey everyone, pushing Friday standup back by 30 minutes so product can finish reviewing the sprint roadmap. Same Zoom link as usual. Let me know if that conflicts.", false, "Work"),
        LabeledEmail("registrar@stanford.edu", "Spring Quarter Course Enrollment Reminder", "Dear student, enrollment for Spring Quarter courses opens Monday at 9:00 AM. Please check your academic advisor approval and degree audit inside the student portal.", false, "Education"),
        LabeledEmail("calendar@google.com", "Invitation: Design Critique @ Tue 2pm – 3pm", "Elena invited you to Design Critique. Agenda: review onboarding illustrations, color contrast tokens, and tablet navigation rail spacing.", false, "Calendar"),
        LabeledEmail("david.kim@airbnb.com", "Reservation confirmed for Portland cabin", "Your host Hannah confirmed your stay from Feb 14 to Feb 17. Check-in instructions and lockbox details will be shared 48 hours before arrival.", false, "Travel"),
        LabeledEmail("digest@acm.org", "Weekly Engineering Digest: On-Device ML", "In this week's issue: efficient quantized models for mobile, benchmarking Naive Bayes against linear classifiers, and designing interpretable confidence interfaces.", false, "Newsletter"),
        LabeledEmail("hr@company.com", "Updated 2027 Holiday Schedule & Benefits", "Hi team, we published the 2027 holiday calendar and open enrollment dates on the intranet. Reach out to People Ops if you have questions about dental or HSA elections.", false, "Work"),
        LabeledEmail("support@dropbox.com", "Monthly summary: 12.4 GB of 2 TB used", "Here is your monthly account overview. Your desktop folder backup completed successfully yesterday with zero sync conflicts.", false, "Account"),
        LabeledEmail("mom@gmail.com", "Sunday dinner plans?", "Hey! Are you free to come over for dinner this Sunday around 6 PM? I'm making lasagna and garlic bread. Let me know if you want to bring anything.", false, "Personal"),
        LabeledEmail("team@figma.com", "Jordan left 2 comments on Dashboard v3", "Jordan mentioned you in Dashboard v3: \"Let's align the confusion matrix cells and add slightly more padding around the precision tile.\"", false, "Dev"),
        LabeledEmail("billing@aws.amazon.com", "Your monthly cloud invoice is available", "Your invoice for December usage totaling $24.18 is ready in the Billing Console. Autopay is scheduled for the 3rd of next month. No action required.", false, "Receipt"),
        LabeledEmail("library@city.gov", "Reminder: Two books due this Friday", "This is a friendly reminder that Designing Data-Intensive Applications and Deep Work are due back on Friday. You can renew online if no one has placed a hold.", false, "Personal"),
        LabeledEmail("no-reply@linkedin.com", "Priya accepted your connection request", "Priya Nair, Staff ML Engineer, is now connected with you. View her recent post on productionizing spam filters and precision-recall tradeoffs.", false, "Social"),
        LabeledEmail("orders@apple.com", "Your order has shipped — Track your delivery", "Good news! Your MacBook Pro charger shipped via UPS. Estimated delivery is Wednesday between 1 PM and 5 PM. View tracking details in your order history.", false, "Receipt"),
        LabeledEmail("clinic@healthcenter.org", "Appointment confirmation: Annual checkup", "Your appointment with Dr. Alvarez is confirmed for Thursday at 11:00 AM. Please arrive 10 minutes early and bring your insurance card.", false, "Personal"),
        LabeledEmail("ops@company.com", "Scheduled database maintenance Saturday night", "We will run a routine PostgreSQL minor upgrade on Saturday from 11:00 PM to 11:45 PM UTC. Brief read-only mode is expected for reporting dashboards.", false, "Work"),
        LabeledEmail("elena.ross@company.com", "Re: Updated slide deck for investor demo", "Thanks for sending the updated deck! The new latency chart looks super crisp. I fixed one minor typo on slide 7 and pushed the final PDF to Drive.", false, "Work"),
        LabeledEmail("billing@spotify.com", "Monthly receipt for your Family plan", "Here is your receipt for $19.99 billed on December 20, 2026. Thanks for being a subscriber. Manage your plan anytime from account settings.", false, "Receipt"),
        LabeledEmail("noreply@notion.so", "Weekly summary of workspace updates", "Three docs were updated this week: Q1 OKRs, Android Release Checklist, and User Feedback Triage. Open Notion to review open comments.", false, "Dev"),
        LabeledEmail("advisor@berkeley.edu", "Thesis feedback and office hours", "Hi, I read through chapter three and left comments on the evaluation methodology section. Drop by office hours on Wednesday afternoon to discuss the ROC plots.", false, "Education"),
        LabeledEmail("alerts@chase.com", "Monthly bank statement is ready to view", "Your checking account statement for November is now available in the Chase mobile app. Log in directly through the app to download your PDF copy.", false, "Account"),
        LabeledEmail("alex.rivera@company.com", "Coffee catchup next Tuesday?", "Hey! It's been a while since we synced outside sprint planning. Want to grab coffee near the park next Tuesday morning around 9:30?", false, "Personal"),
        LabeledEmail("ci@github.com", "Workflow Run Succeeded: Android Release Build", "Build #892 on branch release/2.1 finished in 4m 12s. All 124 tests passed and the signed AAB artifact is ready for QA review.", false, "Dev"),
        LabeledEmail("itinerary@united.com", "Reminder: Check in now for flight UA214", "Check-in is open for your flight tomorrow morning from Seattle to Denver. Select your seat and download your boarding pass in the United app.", false, "Travel"),
        LabeledEmail("newsletter@pragmaticengineer.com", "How mobile teams ship reliable ML pipelines", "This week's deep dive explores on-device feature extraction, shadow deployments, threshold calibration, and collecting clean human-in-the-loop labels.", false, "Newsletter"),
        LabeledEmail("finance@company.com", "November expense report approved", "Good news — your travel expense report totaling $318.40 for the developer conference has been approved and will be reimbursed in Friday's payroll.", false, "Work"),
        LabeledEmail("coach@localrunners.org", "Saturday 10K group run route update", "Morning runners! Because of trail maintenance near the bridge, we'll start at the east pavilion and run the lakeside loop instead. See you at 7:30 AM!", false, "Personal")
    )

    // Held-out labeled validation split (never included in baseline training)
    val validationEmails: List<LabeledEmail> = listOf(
        // SPAM (10)
        LabeledEmail("verify@paypal-security-team.click", "Action Needed: Confirm account to avoid lock", "We noticed unusual sign-in activity. Verify your account and update your billing within 24 hours at http://bit.ly/pp-safe-chk.", true, "Phishing"),
        LabeledEmail("jackpot@mega-slots-promo.win", "Winner! Claim $10,000 Free Bonus Spins!!!", "Congratulations winner! Deposit $20 and claim your prize instantly. Guaranteed payouts right now, act now before tonight!", true, "Gambling"),
        LabeledEmail("bonus@eth-doubler-live.top", "Exclusive Crypto Airdrop — Double Your ETH!", "Send 0.5 ETH and receive 1.0 ETH guaranteed in 5 minutes! Connect wallet and confirm seed phrase at http://104.21.48.9/drop.", true, "Crypto Scam"),
        LabeledEmail("notice@amazon-prime-hold.xyz", "URGENT: Prime Membership Suspended Today", "Billing problem detected! Update your billing card within 24 hours at http://tinyurl.com/prime-fix22 to keep your orders active.", true, "Phishing"),
        LabeledEmail("pharmacy@cheap-meds-rx.work", "70% OFF Prescription Drugs — Overnight Shipping", "Save big with zero prescription needed! Cheap meds, discreet box, bonus discount coupon inside. Order right now!", true, "Pharma"),
        LabeledEmail("parcel@usps-address-fee.top", "Package Held at Depot — Pay $2.15 Fee", "Incomplete address detected. Click http://rb.gy/usps-pay to pay the small customs fee and confirm redelivery within 24 hours.", true, "Delivery Scam"),
        LabeledEmail("growth@instant-seo-blast.buzz", "Explode Traffic by 500% — #1 Ranking Deal", "Guaranteed Google #1 ranking in 7 days! Limited 80% discount for bulk backlinks and email blasts. Buy today!", true, "Marketing Spam"),
        LabeledEmail("desk@chase-wire-check.gq", "ALERT: Verify $1,950 Wire Transfer Immediately", "Unauthorized wire transfer pending! Cancel right now by entering your login password at http://chase-wire-check.gq.", true, "Phishing"),
        LabeledEmail("rewards@target-free-voucher.click", "Claim Your Free $750 Gift Card Today!!!", "You have been selected in our reward survey! Only 2 gift cards left. Click here immediately to claim your prize!", true, "Sweepstakes"),
        LabeledEmail("remote@easy-income-daily.loan", "Earn $3,500 Weekly — Zero Experience Needed!", "Guaranteed passive income working 1 hour daily. Instant crypto payouts! Reply immediately with your phone number.", true, "Job Scam"),

        // HAM (10)
        LabeledEmail("priya.nair@company.com", "API latency benchmarks from staging", "Hi team, I ran the new p95 latency suite after merging the caching patch. Median dropped from 84ms to 31ms. Full spreadsheet linked in the meeting notes.", false, "Work"),
        LabeledEmail("receipts@uber.com", "Your Thursday afternoon trip receipt", "Thanks for riding with Uber. Total fare $18.45 billed to Mastercard ending in 9910. Download your itemized receipt from the app.", false, "Receipt"),
        LabeledEmail("noreply@github.com", "[api-core] Issue #310 assigned to you", "Marcus assigned issue #310: Add pagination tests for export endpoint. Milestone set to v3.4 release next Friday.", false, "Dev"),
        LabeledEmail("admissions@mit.edu", "Webinar reminder: Research Open House", "Reminder that our virtual research showcase starts tomorrow at 3:00 PM EST. Calendar link and speaker agenda are attached.", false, "Education"),
        LabeledEmail("jenna.lee@company.com", "Updated Q1 product roadmap slides", "Hey, I finished incorporating your feedback into the roadmap deck. Let's walk through it quickly during tomorrow's standup.", false, "Work"),
        LabeledEmail("reservations@southwest.com", "Itinerary confirmed: Austin round-trip", "Booking confirmation #R4T9PL. Departing March 4 at 10:05 AM. Remember you can check in 24 hours before departure.", false, "Travel"),
        LabeledEmail("security@google.com", "Monthly security checkup summary", "Your account passed all recent checks: 2-Step Verification is enabled and no unfamiliar devices signed in this month.", false, "Account"),
        LabeledEmail("ben.park@gmail.com", "Photos from Saturday's hike", "Hey! Uploaded the trail photos from Mount Tam to our shared album. That fog over the ridge turned out awesome. Catch up soon!", false, "Personal"),
        LabeledEmail("billing@slack.com", "Invoice #SL-4429 paid for Pro plan", "Receipt for your monthly Slack Pro subscription ($42.50). Next scheduled billing date is January 22, 2027.", false, "Receipt"),
        LabeledEmail("events@kotlinconf.org", "Call for speakers closes next week", "Friendly reminder that session proposals for next year's developer conference close Friday at midnight CET. We look forward to reading your talks.", false, "Newsletter")
    )

    // Initial inbox emails shown to the user (varied difficulty including borderline cases)
    val incomingInbox: List<LabeledEmail> = listOf(
        LabeledEmail(
            sender = "alerts@paypal-verify-desk.xyz",
            subject = "URGENT: Verify your account within 24 hours!!!",
            body = "Dear customer, unusual sign-in detected from an unknown location. Your account balance will be suspended unless you verify your password immediately at http://bit.ly/pp-verify-desk.",
            isSpam = true,
            category = "Phishing",
            timestampOffsetMinutes = 4
        ),
        LabeledEmail(
            sender = "sarah.chen@company.com",
            subject = "Re: On-device ML evaluation deck",
            body = "Looks great! The precision and recall numbers are solid and the confusion matrix is super clear. Let's review the threshold slider during Tuesday's standup.",
            isSpam = false,
            category = "Work",
            timestampOffsetMinutes = 18
        ),
        LabeledEmail(
            sender = "drops@solana-bonus-claim.click",
            subject = "Claim 5,000 FREE Tokens — Double Your Balance Today!",
            body = "Limited airdrop ending in 30 minutes! Connect your wallet and enter your seed phrase at http://185.112.90.4/airdrop for guaranteed 200% APY return. Act now!",
            isSpam = true,
            category = "Crypto Scam",
            timestampOffsetMinutes = 42
        ),
        LabeledEmail(
            sender = "receipts@stripe.com",
            subject = "Your receipt from GitHub Copilot #8812-4091",
            body = "Receipt for $10.00 paid on December 22, 2026 via Visa ending in 4242. No action required. Manage your subscription inside billing settings.",
            isSpam = false,
            category = "Receipt",
            timestampOffsetMinutes = 75
        ),
        LabeledEmail(
            sender = "newsletter@techdeals-weekly.com",
            subject = "Weekend flash sale: 40% off mechanical keyboards",
            body = "Hi subscriber, our monthly hardware digest features 40% off ergonomic keyboards, USB-C hubs, and studio monitors through Sunday. View curated picks or unsubscribe anytime.",
            isSpam = false,
            category = "Promo",
            timestampOffsetMinutes = 120
        ),
        LabeledEmail(
            sender = "delivery@ups-fee-notice.top",
            subject = "Parcel Held: Pay $2.45 redelivery fee",
            body = "We could not deliver your package due to an unpaid customs fee of $2.45. Click http://tinyurl.com/ups-hold-245 within 24 hours to settle the invoice and schedule delivery.",
            isSpam = true,
            category = "Delivery Scam",
            timestampOffsetMinutes = 165
        ),
        LabeledEmail(
            sender = "notifications@github.com",
            subject = "[mailguard] PR #189 approved by @elena",
            body = "Elena approved pull request #189: Add confidence calibration histogram to telemetry dashboard. All 62 unit tests passed cleanly on CI.",
            isSpam = false,
            category = "Dev",
            timestampOffsetMinutes = 210
        ),
        LabeledEmail(
            sender = "desk@microsoft-password-expire.icu",
            subject = "Final Warning: Mailbox password expires in 2 hours",
            body = "Your corporate password expires today. Keep your current password and avoid losing emails by signing in at http://ms-expire-check.icu/reset immediately.",
            isSpam = true,
            category = "Phishing",
            timestampOffsetMinutes = 285
        ),
        LabeledEmail(
            sender = "confirmations@delta.com",
            subject = "Trip receipt & boarding reminder: DL1092",
            body = "Your flight confirmation is ready for January 8. Confirmation code: M9K4XZ. Check-in opens 24 hours before departure at terminal 2.",
            isSpam = false,
            category = "Travel",
            timestampOffsetMinutes = 360
        ),
        LabeledEmail(
            sender = "offers@seo-growth-agency.work",
            subject = "Quick question about boosting your site traffic",
            body = "Hi team, we noticed your app could rank #1 on Google fast with our automated backlinks package. Offering a special 60% discount this week if you reply!",
            isSpam = true,
            category = "Marketing Spam",
            timestampOffsetMinutes = 490
        ),
        LabeledEmail(
            sender = "alex.rivera@gmail.com",
            subject = "Dinner & board games Friday?",
            body = "Hey! A few of us are getting together at my place Friday evening around 7 PM for tacos and Catan. Let me know if you can make it and I'll save a seat.",
            isSpam = false,
            category = "Personal",
            timestampOffsetMinutes = 610
        ),
        LabeledEmail(
            sender = "claims@costco-prize-survey.click",
            subject = "CONGRATULATIONS! Free $500 Gift Card Selected!",
            body = "Complete a quick 20-second survey to claim your prize right now! Only 2 rewards remaining. Hurry before this offer expires today!!!",
            isSpam = true,
            category = "Sweepstakes",
            timestampOffsetMinutes = 790
        ),
        LabeledEmail(
            sender = "hr@company.com",
            subject = "Reminder: Submit Q4 self-review by Thursday",
            body = "Friendly reminder that quarterly self-evaluations are due this Thursday at 5 PM. Use the shared template in the People Ops portal. Reach out with questions.",
            isSpam = false,
            category = "Work",
            timestampOffsetMinutes = 980
        ),
        LabeledEmail(
            sender = "security@chase.com",
            subject = "Notice: New device signed in to your account",
            body = "We noticed a sign-in from your Pixel phone in Seattle. If this was you, no action is needed. If not, open the official Chase app directly to review security settings.",
            isSpam = false,
            category = "Account",
            timestampOffsetMinutes = 1140
        ),
        LabeledEmail(
            sender = "invoice@norton-auto-renew.top",
            subject = "Invoice #77421 — $429.99 Auto-Renewal Processed",
            body = "Your annual antivirus protection plan has renewed for $429.99 USD. To cancel and request an instant refund, click http://shorturl.at/cancel-429 immediately.",
            isSpam = true,
            category = "Fake Invoice",
            timestampOffsetMinutes = 1420
        ),
        LabeledEmail(
            sender = "advisor@stanford.edu",
            subject = "Feedback on your ML paper draft",
            body = "Great progress on the Naive Bayes smoothing section. Please add a precision-recall note for the borderline newsletters and send the revised PDF before Wednesday office hours.",
            isSpam = false,
            category = "Education",
            timestampOffsetMinutes = 1690
        )
    )

    val scanPresets: List<ScanPreset> = listOf(
        ScanPreset(
            id = "preset_phish",
            label = "Bank Phish",
            badge = "High Risk",
            isLikelySpam = true,
            sender = "security@wellsfargo-verify-99.xyz",
            subject = "URGENT: Account Locked — Verify Identity Now!",
            body = "Unusual sign-in detected! Your account will be suspended within 24 hours. Enter your password and confirm your billing card at http://bit.ly/wf-unlock99 immediately."
        ),
        ScanPreset(
            id = "preset_crypto",
            label = "Crypto Scam",
            badge = "Threat",
            isLikelySpam = true,
            sender = "bonus@binance-airdrop-vip.top",
            subject = "Claim FREE 1.5 BTC Giveaway — Ends Tonight!!!",
            body = "Double your BTC and ETH with guaranteed 300% APY return! Connect your wallet and enter your seed phrase at http://198.51.100.7/claim before spots run out!"
        ),
        ScanPreset(
            id = "preset_work",
            label = "Work Sync",
            badge = "Safe",
            isLikelySpam = false,
            sender = "maya.patel@company.com",
            subject = "Design review notes & next sprint action items",
            body = "Hi team, attached are the meeting notes from this morning's review. Please update the API schema and pull request tests before Friday standup."
        ),
        ScanPreset(
            id = "preset_receipt",
            label = "Receipt",
            badge = "Safe",
            isLikelySpam = false,
            sender = "receipts@stripe.com",
            subject = "Your receipt from Notion #2091-4420",
            body = "Thank you for your payment of $12.00 on December 22, 2026 via Visa ending in 1842. Your next billing date is January 22, 2027. No action needed."
        ),
        ScanPreset(
            id = "preset_borderline",
            label = "Promo Edge",
            badge = "Borderline",
            isLikelySpam = false,
            sender = "deals@cloud-tools-digest.work",
            subject = "Special 50% off annual developer plan",
            body = "Hey builder, our winter promotion gives 50% discount on pro analytics seats through Friday. Claim the limited offer in your workspace settings or unsubscribe."
        )
    )
}
