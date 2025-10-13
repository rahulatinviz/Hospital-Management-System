# Login Credentials

## How to Login

The application supports login using **either username OR email** in the username field.

### Login Form
- **URL**: http://localhost:8080/login
- **Username Field**: Enter either username or email
- **Password**: password123 (for all sample accounts)

## Sample Accounts

| Role | Username | Email | Password |
|------|----------|-------|----------|
| 👨‍💼 Admin | `admin` | `admin@hospital.com` | `password123` |
| 👨‍⚕️ Doctor | `dr.sarah` | `sarah@hospital.com` | `password123` |
| 👩‍⚕️ Nurse | `nurse.emily` | `emily@hospital.com` | `password123` |
| 💊 Pharmacist | `pharm.robert` | `robert@hospital.com` | `password123` |
| 📋 Receptionist | `recep.lisa` | `lisa@hospital.com` | `password123` |

## Login Examples

### Option 1: Login with Username
```
Username: admin
Password: password123
```

### Option 2: Login with Email
```
Username: admin@hospital.com
Password: password123
```

**Both options work!** The system automatically detects whether you entered a username or email.

## Troubleshooting

### "Invalid username or password" Error

1. **Check username/email**: Make sure you're using the correct username (e.g., `admin`) or email (e.g., `admin@hospital.com`)

2. **Check password**: The password is `password123` (all lowercase, no spaces)

3. **Verify data is loaded**:
   ```bash
   # Check if users exist in database
   mysql -u root -p12345678 hospital_v2_db -e "SELECT username, email FROM employee;"
   ```

4. **Common mistakes**:
   - Using `Admin` instead of `admin` (case-sensitive)
   - Adding spaces before/after password
   - Using wrong email domain

### Database Check

To verify the admin user exists:
```bash
mysql -u root -p12345678 hospital_v2_db -e "SELECT id, username, email, category_id FROM employee WHERE username='admin';"
```

Expected output:
```
id  username  email                 category_id
1   admin     admin@hospital.com   1
```

## Security Notes

- Passwords are encrypted using BCrypt (strength 12)
- The stored hash for "password123" is: `$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em`
- Sessions are managed by Spring Security
- After successful login, you'll be redirected to your role-specific dashboard

## Password Reset

To reset a password in the database:
```bash
# The BCrypt hash below is for "password123"
mysql -u root -p12345678 hospital_v2_db -e "UPDATE employee SET password='$2a$12$5x6s6MkwFaeKPMb2v8rNtOA4gnDrjLaJQCb7WtNd8KPel5EyY21Em' WHERE username='admin';"
```
