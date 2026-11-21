# GigVerse manual testing guide

This project is a Java 21 JavaFX desktop application backed by Oracle XE. The default local configuration uses the mock email and payment adapters and `dev-email-only` enrollment, so the core demo does not need a real email provider or payment account.

## 1. Prepare the environment

1. Install JDK 21 and Maven.
2. Start Oracle XE 21c and make sure the pluggable database is available at `localhost:1521/XEPDB1`.
3. Create the application user once as SYSDBA:

```sql
ALTER SESSION SET CONTAINER = XEPDB1;
CREATE USER gigverse IDENTIFIED BY gigverse_pw QUOTA UNLIMITED ON USERS;
GRANT CREATE SESSION, CREATE TABLE, CREATE SEQUENCE, CREATE VIEW TO gigverse;
```

4. Copy `src/main/resources/app.properties.example` to `src/main/resources/app.properties` if needed, then set `db.user`, `db.password`, and `db.url` for your Oracle installation. Keep `gateway=mock`, `email=mock`, and `enrollment=dev-email-only` for the simplest demo.
5. Run `mvn clean test`.
6. Start the UI with `mvn javafx:run`.

On first launch, GigVerse creates the schema and seeds NUST, FAST, and the standard skills. If startup fails, the app now shows the configuration/database error instead of closing silently.

For the guided demo, optionally set `GIGVERSE_DEMO_PASSWORD` in the launch environment to a password of your choice (at least eight characters). In development enrollment mode with the mock gateway, startup creates any missing `omar`, `sara`, and `zain` accounts. Use the account name as the login ID. Sara starts with the Java skill and a demo payout account. Zain starts with expired enrollment for the renewal demo. Existing accounts retain their passwords and profile data. The seeder does not add verified enrollment feed entries.

## 2. Registration and login

1. Click **Register**.
2. Enter a name, a valid demo university email such as `tester@nust.edu.pk`, any roll number, a program, and a password with at least 8 characters, one letter, and one digit.
3. Click **Send code**. In mock-email mode, copy the displayed demo code.
4. Enter the code and click **Verify and register**.
5. Log in using the email or roll number and the same password.
6. Confirm that the dashboard opens.

Negative checks:

- Blank fields show a validation error.
- `gmail.com` or an unknown university domain is rejected.
- A weak password is rejected.
- A wrong verification code is rejected.
- Registering the same email or roll number twice is rejected.
- Logging in with a wrong password is rejected.
- **Logout** returns to the login screen and protected screens cannot be used without logging in.

## 3. Profile, skills, and payout account

1. Open **Profile / Portfolio**.
2. Use the displayed available skill IDs to add at least two skills.
3. Add a portfolio item with a title, category, link/file value, and a valid `YYYY-MM-DD` completion date.
4. Confirm it appears in the portfolio list.
5. Enter its ID and delete it; confirm it disappears.
6. Set a payout account with a reference, title, and provider.
7. Confirm the displayed account reference is masked.

Negative checks:

- Invalid dates and missing required portfolio fields are rejected.
- Adding/removing a nonexistent skill is rejected.
- A payout account with missing values is rejected.

## 4. Post and browse gigs

1. Open **Post Gig**.
2. Use one or more seeded skill IDs.
3. Enter a title, description, category, positive minimum and maximum budgets, and a future deadline.
4. Submit and confirm the success message.
5. Open **Browse / Search Gigs** and confirm the gig appears for a freelancer with a matching skill.
6. Try keyword, category, minimum/maximum budget, sorting, view details, and an empty result.

Negative checks:

- Empty title/description/category, non-positive budgets, maximum below minimum, past deadline, and no skill IDs are rejected.
- A freelancer cannot bid on their own gig.
- A gig with no matching skill is not returned by matching browse.
- An expired gig cannot accept a new bid.

## 5. Bid, contract, and milestones

For a full two-user flow, create a second account using another email/roll number, then use one account as the client and the other as the freelancer.

1. As the freelancer, add the required skill and a payout account, then open **Browse / Search Gigs**.
2. Select the client gig, click **Place bid**, and submit an amount, delivery days, and proposal.
3. As the client, open **Review Bids**, enter the gig ID, load bids, select a bid, view it, and accept it.
4. Confirm that a contract ID is shown and that other pending bids are rejected.
5. As the client, open **Milestones**, select the contract, and add the schedule. The amounts must total the agreed amount. Select **Remove selected draft** to correct a draft before proposing.
6. Propose the milestones. As the freelancer, open **Milestones**, select the same contract, inspect the dates and amounts with **Review proposed**, then select **Agree milestones**.
7. As the freelancer, open **Contract**, load the accepted bid and select **Confirm contract**. Reload the contract to verify it is active.
8. Open **My Gigs / My Bids** on the dashboard to check gig IDs, bid IDs and statuses.

Negative checks:

- Duplicate bids are rejected.
- Bidding above the budget requires explicit confirmation. Invalid delivery days are rejected.
- Milestone totals above or below the agreed contract amount are rejected at proposal time.
- More than 10 milestones are rejected.
- Due dates before the minimum interval or after the contract deadline are rejected.
- Users who are not part of the contract cannot manage it.

## 6. Submit, approve, and pay

1. As the freelancer, open **Submit Work**.
2. Select the contract and milestone, then submit a deliverable with notes.
3. As the client, open **Payments**, select the milestone and click **Review submitted work**. Check the deliverable and notes. To test a revision, click **Request changes**, have the freelancer submit again, and review the new submission.
4. Click **Start / reopen checkout**. In mock mode choose **Declined demo card (0000)**, then **Confirm payment / retry payout**. Verify the milestone remains submitted. Select **Approved demo card** and confirm again.
5. With the optional Safepay sandbox, complete the displayed checkout URL before confirming. Reopening checkout uses the same tracker. Freelancer payouts are simulated in both demo adapters.
6. Reselect the paid milestone and repeat confirmation. Verify the same payment remains, then check that the contract and gig complete after all milestones are paid. A pending payout can be retried from this screen.

Negative checks:

- A client cannot submit work and a freelancer cannot approve payment.
- Payment cannot be made before work is submitted.
- A missing freelancer payout account is rejected before the gateway charge is attempted.
- A paid milestone cannot be paid again.

The automated workflow tests exercise the JDBC repositories against H2 in Oracle compatibility mode. Run the manual checks against Oracle XE to verify the installed database and desktop together.

## 7. Reviews

1. After contract completion, as the client submit a rating from 1 to 5 and an optional comment.
2. As the freelancer, submit the other review.
3. Confirm a second review by the same user for the same contract is rejected.
4. Try ratings 0 and 6 and a comment longer than 500 characters; both must be rejected.
5. Reopen the relevant profile and confirm the average rating changed.

## 8. UI and resilience checks

- Resize the window down to the minimum size and confirm screens remain usable with scrolling.
- Use keyboard Tab navigation through forms and activate buttons with Enter/Space.
- Confirm long descriptions wrap instead of overflowing.
- Confirm buttons visibly change on hover and disabled controls do not look actionable.
- Close and relaunch the app; previously saved records remain.
- Stop Oracle and relaunch: verify the startup error is understandable. Restart Oracle and confirm the app works again.

## 9. Evidence to record for the demo

Record screenshots or IDs for: a registered account, a posted gig, a submitted bid, an accepted contract, agreed milestones, a submitted work item, a successful mock payment transaction, and two completed reviews. Also record one validation failure from each major flow and the output of `mvn clean test`.
