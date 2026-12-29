Feature: Case Management API returns the right error code for every invalid request

  # One row per wrong input: the API must answer with its documented status and error code.
  # They are quick enough to run before every push (scripts/pre-push.sh).

  Background:
    * url baseUrl
    * path '/v1/cases'
    * def validUetr = '3f2b8c1e-5d4a-4e6b-9c7d-1a2b3c4d5e6f'

  Scenario: a valid recall request opens a case
    Given request { uetr: '#(validUetr)', senderBic: 'BANKUS33XXX', receiverBic: 'BANKGB2L', caseType: 'RECALL' }
    When method post
    Then status 201
    And match response == { caseId: '#string', status: 'OPEN', senderCountry: 'US' }

  Scenario Outline: <case> -> <status> <code>
    Given request { uetr: '<uetr>', senderBic: '<sender>', receiverBic: '<receiver>', caseType: '<type>' }
    When method post
    Then status <status>
    And match response == { code: '<code>', message: '#string' }

    Examples:
      | case                          | uetr                                 | sender      | receiver | type   | status | code  |
      | missing uetr                  |                                      | BANKUS33XXX | BANKGB2L | RECALL | 400    | CM001 |
      | uetr is not a UUID v4         | 12345                                | BANKUS33XXX | BANKGB2L | RECALL | 400    | CM002 |
      | invalid sender BIC            | 3f2b8c1e-5d4a-4e6b-9c7d-1a2b3c4d5e6f | BANK        | BANKGB2L | RECALL | 422    | CM003 |
      | invalid receiver BIC          | 3f2b8c1e-5d4a-4e6b-9c7d-1a2b3c4d5e6f | BANKUS33XXX | gb-bank  | RECALL | 422    | CM003 |
      | unsupported case type         | 3f2b8c1e-5d4a-4e6b-9c7d-1a2b3c4d5e6f | BANKUS33XXX | BANKGB2L | REFUND | 422    | CM006 |
      | unknown payment               | 0b1c2d3e-4f5a-4b6c-8d7e-9f0a1b2c3d4e | BANKUS33XXX | BANKGB2L | RECALL | 404    | CM004 |

  Scenario: a second case for the same payment is rejected
    * def body = { uetr: '7a9e0b2c-4f1d-4a3e-8b5c-6d7e8f9a0b1c', senderBic: 'BANKGB2L', receiverBic: 'BANKUS33XXX', caseType: 'STOP' }
    Given request body
    When method post
    Then status 201
    Given path '/v1/cases'
    And request body
    When method post
    Then status 409
    And match response.code == 'CM005'
