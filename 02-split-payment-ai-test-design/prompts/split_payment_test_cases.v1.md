# Prompt template: split-payment test cases · v1

Variables: {requirement}

Write test cases for this requirement: {requirement}
For each case give: ID, title, preconditions, input (refer to a test-data record), expected result, and the rule it
covers. Include at least: a valid split, the minimum and maximum bank count (2 and 20), a split whose shares do not add
up, an invalid IBAN, a duplicate BIC. Output a Markdown table only.

Every generated case is reviewed by a person before it is added to the suite.
