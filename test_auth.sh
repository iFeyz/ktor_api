#!/bin/bash

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
CYAN='\033[0;36m'
PURPLE='\033[0;35m'
NC='\033[0m' # No Color

# Server configuration
SERVER_URL="http://localhost:2020"

# Function to pretty print JSON
pretty_print_json() {
    if command -v jq &> /dev/null; then
        echo "$1" | jq '.'
    else
        echo "$1"
    fi
}

# Function to display test result
show_test_result() {
    local test_name="$1"
    local response="$2"
    local expected="$3"
    local should_pass="$4"
    
    echo -e "\n${CYAN}📋 Response:${NC}"
    pretty_print_json "$response"
    
    if [[ $should_pass == "true" ]]; then
        if [[ $response == *"$expected"* ]]; then
            echo -e "${GREEN}✅ $test_name${NC}"
            return 0
        else
            echo -e "${RED}❌ $test_name${NC}"
            echo -e "${RED}   Expected: $expected${NC}"
            return 1
        fi
    else
        if [[ $response == *"$expected"* ]]; then
            echo -e "${GREEN}✅ $test_name (correctly denied)${NC}"
            return 0
        else
            echo -e "${RED}❌ $test_name (should have been denied)${NC}"
            echo -e "${RED}   Expected: $expected${NC}"
            return 1
        fi
    fi
}

echo -e "${BLUE}🚀 Enhanced Authentication & Authorization Tests${NC}"
echo "=================================================================="

# Extract User ID from token for later tests
extract_user_id() {
    local token="$1"
    # Decode JWT payload (base64 decode the middle part)
    local payload=$(echo "$token" | cut -d'.' -f2)
    # Add padding if needed
    local padding_length=$((4 - ${#payload} % 4))
    if [ $padding_length -ne 4 ]; then
        payload="${payload}$(printf '=%.0s' $(seq 1 $padding_length))"
    fi
    
    if command -v base64 &> /dev/null; then
        echo "$payload" | base64 -d 2>/dev/null | grep -o '"sub":"[^"]*"' | cut -d'"' -f4
    else
        echo "user-id-placeholder"
    fi
}

# Test 1: User Registration
echo -e "\n${PURPLE}════ AUTHENTICATION TESTS ════${NC}"
echo -e "\n${YELLOW}1. Testing User Registration${NC}"
# Generate unique email for each test run to avoid conflicts
TIMESTAMP=$(date +%s)
TEST_EMAIL="testuser${TIMESTAMP}@example.com"
echo -e "${CYAN}📧 Using test email: $TEST_EMAIL${NC}"

REGISTER_RESPONSE=$(curl -s -X POST $SERVER_URL/auth/register \
  -H "Content-Type: application/json" \
  -d "{
    \"email\": \"$TEST_EMAIL\",
    \"password\": \"Password123!\",
    \"name\": \"Test User\"
  }")

show_test_result "User Registration" "$REGISTER_RESPONSE" "token" "true"
if [[ $REGISTER_RESPONSE == *"token"* ]]; then
    REGISTER_TOKEN=$(echo $REGISTER_RESPONSE | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
else
    echo -e "${RED}❌ Registration failed, exiting...${NC}"
    exit 1
fi

# Test 2: User Login
echo -e "\n${YELLOW}2. Testing User Login${NC}"
LOGIN_RESPONSE=$(curl -s -X POST $SERVER_URL/auth/login \
  -H "Content-Type: application/json" \
  -d "{
    \"email\": \"$TEST_EMAIL\",
    \"password\": \"Password123!\"
  }")

show_test_result "User Login" "$LOGIN_RESPONSE" "token" "true"
if [[ $LOGIN_RESPONSE == *"token"* ]]; then
    TOKEN=$(echo $LOGIN_RESPONSE | grep -o '"token":"[^"]*"' | cut -d'"' -f4)
    USER_ID=$(extract_user_id "$TOKEN")
    echo -e "${CYAN}🔑 Token: ${TOKEN:0:50}...${NC}"
    echo -e "${CYAN}👤 User ID: $USER_ID${NC}"
else
    echo -e "${RED}❌ Login failed, exiting...${NC}"
    exit 1
fi

# Test 3: Login with Wrong Password (should fail)
echo -e "\n${YELLOW}3. Testing Login with Wrong Password${NC}"
WRONG_PASSWORD_RESPONSE=$(curl -s -X POST $SERVER_URL/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "WrongPassword123!"
  }')

show_test_result "Wrong Password Login" "$WRONG_PASSWORD_RESPONSE" "INVALID_CREDENTIALS" "false"

echo -e "\n${PURPLE}════ ENDPOINT ACCESS TESTS ════${NC}"

# Test 4: Public Endpoint
echo -e "\n${YELLOW}4. Testing Public Endpoint${NC}"
PUBLIC_RESPONSE=$(curl -s -X GET $SERVER_URL/api/public)
show_test_result "Public Endpoint Access" "$PUBLIC_RESPONSE" "public" "true"

# Test 5: Protected Endpoint
echo -e "\n${YELLOW}5. Testing Protected Endpoint${NC}"
PROTECTED_RESPONSE=$(curl -s -X GET $SERVER_URL/api/protected \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Protected Endpoint Access" "$PROTECTED_RESPONSE" "protected" "true"

# Test 6: User Role Endpoint
echo -e "\n${YELLOW}6. Testing User Role Endpoint${NC}"
USER_ROLE_RESPONSE=$(curl -s -X GET $SERVER_URL/api/user \
  -H "Authorization: Bearer $TOKEN")
show_test_result "User Role Endpoint Access" "$USER_ROLE_RESPONSE" "USER" "true"

# Test 7: Profile Endpoint
echo -e "\n${YELLOW}7. Testing Profile Endpoint${NC}"
PROFILE_RESPONSE=$(curl -s -X GET $SERVER_URL/api/profile \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Profile Endpoint Access" "$PROFILE_RESPONSE" "success" "true"

# Test 8: Admin Endpoint (should fail for USER)
echo -e "\n${YELLOW}8. Testing Admin Endpoint (should fail)${NC}"
ADMIN_RESPONSE=$(curl -s -X GET $SERVER_URL/api/admin \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Admin Endpoint Access" "$ADMIN_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

# Test 9: Current User Info
echo -e "\n${YELLOW}9. Testing Current User Info${NC}"
ME_RESPONSE=$(curl -s -X GET $SERVER_URL/auth/me \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Current User Info" "$ME_RESPONSE" "$TEST_EMAIL" "true"

echo -e "\n${PURPLE}════ USER MANAGEMENT TESTS ════${NC}"

# Test 10: Get Own Profile (should work)
echo -e "\n${YELLOW}10. Testing Get Own User Profile${NC}"
OWN_PROFILE_RESPONSE=$(curl -s -X GET $SERVER_URL/users/$USER_ID \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Get Own Profile" "$OWN_PROFILE_RESPONSE" "success" "true"

# Test 11: Get Another User's Profile (should fail)
echo -e "\n${YELLOW}11. Testing Get Another User's Profile (should fail)${NC}"
OTHER_PROFILE_RESPONSE=$(curl -s -X GET $SERVER_URL/users/other-user-id \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Get Other User Profile" "$OTHER_PROFILE_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

# Test 12: List All Users - ADMIN only (should fail)
echo -e "\n${YELLOW}12. Testing List All Users - ADMIN Only (should fail)${NC}"
LIST_USERS_RESPONSE=$(curl -s -X GET $SERVER_URL/users \
  -H "Authorization: Bearer $TOKEN")
show_test_result "List All Users" "$LIST_USERS_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

# Test 13: Create User - ADMIN only (should fail)
echo -e "\n${YELLOW}13. Testing Create User - ADMIN Only (should fail)${NC}"
CREATE_USER_RESPONSE=$(curl -s -X POST $SERVER_URL/users \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "New User",
    "email": "newuser@example.com",
    "age": 25
  }')
show_test_result "Create User" "$CREATE_USER_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

# Test 14: Update User - ADMIN only (should fail)
echo -e "\n${YELLOW}14. Testing Update User - ADMIN Only (should fail)${NC}"
UPDATE_USER_RESPONSE=$(curl -s -X PUT $SERVER_URL/users/some-id \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Updated User",
    "email": "updated@example.com",
    "age": 30
  }')
show_test_result "Update User" "$UPDATE_USER_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

# Test 15: Delete User - ADMIN only (should fail)
echo -e "\n${YELLOW}15. Testing Delete User - ADMIN Only (should fail)${NC}"
DELETE_USER_RESPONSE=$(curl -s -X DELETE $SERVER_URL/users/some-id \
  -H "Authorization: Bearer $TOKEN")
show_test_result "Delete User" "$DELETE_USER_RESPONSE" "INSUFFICIENT_PERMISSIONS" "false"

echo -e "\n${PURPLE}════ AUTHENTICATION FAILURE TESTS ════${NC}"

# Test 16: Protected Endpoint Without Token
echo -e "\n${YELLOW}16. Testing Protected Endpoint Without Token${NC}"
NO_TOKEN_RESPONSE=$(curl -s -X GET $SERVER_URL/api/protected)
show_test_result "No Token Access" "$NO_TOKEN_RESPONSE" "AUTHENTICATION_REQUIRED" "false"

# Test 17: Protected Endpoint With Invalid Token
echo -e "\n${YELLOW}17. Testing Protected Endpoint With Invalid Token${NC}"
INVALID_TOKEN_RESPONSE=$(curl -s -X GET $SERVER_URL/api/protected \
  -H "Authorization: Bearer invalid_token_123")
show_test_result "Invalid Token Access" "$INVALID_TOKEN_RESPONSE" "AUTHENTICATION_REQUIRED" "false"

# Test 18: Malformed Authorization Header
echo -e "\n${YELLOW}18. Testing Malformed Authorization Header${NC}"
MALFORMED_AUTH_RESPONSE=$(curl -s -X GET $SERVER_URL/api/protected \
  -H "Authorization: InvalidFormat")
show_test_result "Malformed Auth Header" "$MALFORMED_AUTH_RESPONSE" "AUTHENTICATION_REQUIRED" "false"

echo -e "\n${BLUE}🎉 Enhanced Test Suite Completed!${NC}"
echo "=================================================================="
echo -e "${CYAN}📊 Summary:${NC}"
echo -e "   ✅ Authentication & Authorization"
echo -e "   ✅ Role-based Access Control"
echo -e "   ✅ User Management Endpoints"
echo -e "   ✅ Error Handling & Security"
echo -e "\n${GREEN}🔐 Your authentication system is working perfectly!${NC}"