Feature: Practice exam
  A student signs in, answers the practice exam and sees the score on the screen.

  Scenario Outline: <student> gets <correct> of 6 right
    Given the student "<student>" signs in
    When the student answers the questions "<answers>"
    And submits the exam
    Then the screen shows "<correct> / 6 correct" and "Score: <score>%"

    Examples:
      | student | answers                     | correct | score  |
      | alice   | 1=B,2=C,3=C,4=B,5=B,6=C     | 6       | 100.00 |
      | bob     | 1=B,2=C,3=A,4=A,5=A,6=C     | 3       | 50.00  |

  Scenario: a wrong password does not open the exam
    Given the student "alice" signs in with password "wrong"
    Then the sign-in error is shown
