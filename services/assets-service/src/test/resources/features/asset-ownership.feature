Feature: Asset ownership
  Inventory is private to the owner identified by IAM.

  Scenario Outline: Another owner cannot read or delete a registered asset
    Given owner 101 has registered a "<asset>" with a different owner in the payload
    When owner 202 requests the registered asset
    Then the response status is 404
    When owner 202 deletes the registered asset
    Then the response status is 404
    When owner 101 requests the registered asset
    Then the response status is 200
    And the asset belongs to owner 101

    Examples:
      | asset     |
      | sites     |
      | equipment |

  Scenario Outline: Inventory requires authentication
    When an anonymous client lists "<asset>"
    Then the response status is 401

    Examples:
      | asset     |
      | sites     |
      | equipment |
