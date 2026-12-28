# Changelog

## [0.8.8] 
- Fix OpenLDAP/LLDAP password modify request encoding when the DN and password exceed 127 bytes (GH-35)
- Fix eDirectory NMAS request encoding for requests larger than 1024 bytes
- Fix eDirectory NMAS request encoding of integers larger than 127, which caused challenge/response writes to fail
- Fix JLDAPProviderImpl NullPointerException when an extended operation response has no value
- ChaiUser#changePassword now fails with PASSWORD_BADOLDPASSWORD if the old password is not correct on OpenLDAP, LLDAP, 389 Directory Server, FreeIPA, ApacheDS and generic directories, which previously ignored it. Use ChaiUser#setPassword for administrative changes
- ChaiUser#changePassword reports PASSWORD_BADOLDPASSWORD on eDirectory, Active Directory and Oracle DS if the old password is not correct
+ Add ChaiUtility#createGroup method that uses the exact group name and sets initial members (GH-15)

## [0.8.7] 
+ Add support for LLDAP directory
- Fix for 389DS group membership attributes (pull request #31)
- Update dependencies

## [0.8.6] - Released 2024-008-26
- Fix issue with PBKDF2 based hashes not handling case-insensitive non-lowercase answers (GH-29)
+ Improve ldap connection failure error messages

## [0.8.5] - Released 2023-05-02
- Continued hash iteration count default improvements based on performance benchmarks
  - Improved JNDI error handling for some concurrency scenarios
  - Added support for concurrent hash generation during ResponseSet creation

## [0.8.4] - Released 2023-02-08
- Revert logging to Log4j and replace library with reload4j
  -  Will re-address SLF4J in a future update
- Update C/R hash iteration defaults to modern values
  - 1,000,000 for default PBKDF2/SHA512 method
- Improved lock management for fail-over wrapper

## [0.8.3] - Released 2022-10-30
- Change logging API to SLF4J
- Correct readGUID() for DirectoryServer389 to properly read nsUniqueId attribute
- Update dependencies
- Update build to improve reproducibility
+ Add directory handler for FreeIPA (thanks edvalley!)
+ Add directory handler for ApacheDS 
+ Add chaiEntry#hasChildren method

## [0.8.2] - Released 2022-12-01
- Swap jdom with chaixml libraries
- Swap external B64 library with JDK B64 library
- Update dependencies
- OpenLDAP error map fixes 
+ Javadoc additions and corrections
+ JDK 17 compatability 

 