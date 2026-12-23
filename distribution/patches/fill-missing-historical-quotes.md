# Fill missing historical quotes

The Online menu offers full-history retrieval for all securities or the current selection. Each provider receives a detached security with the same configuration and an empty historical price list. Existing feed implementations select the extent of available history and parse the response. Only dates absent from the actual security history are inserted, including dates before its first stored quote. Existing zero values and the last historical quote are preserved. The independent latest quote is untouched.

Ordinary quote updates retain their original selection, identity and replacement behaviour. The anomaly-detection patch is currently disabled in the cumulative candidate.

## Screenshots

![Online menu with both fill missing historical quotes commands highlighted](../screenshots/fill-missing-historical-quotes.png)

*Retrieve missing quotes for all securities or for the selected securities.*

## Regression plan

- Verify full-history provider input, insertion before and between stored dates, preservation of existing quotes and zero values, latest quote and identity.
- Repeat retrieval to verify idempotence; verify standard latest and historical quote update regressions.
- Manually compare both Online menu actions on a security with gaps and a shortened history.

## Verification

Manually verified in Custom 0.91.0-r3-dev25.
