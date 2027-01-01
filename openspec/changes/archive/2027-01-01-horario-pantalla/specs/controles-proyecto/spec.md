# Spec Delta

## MODIFIED Requirements

### Requirement: Permisos aceptados
El control SHALL fallar cuando la APK pide un permiso de Android que el usuario no aceptó. Los aceptados son dos: mantener la tablet
despierta (`WAKE_LOCK`) y enterarse de que se reinició (`RECEIVE_BOOT_COMPLETED`).

#### Scenario: Ningún permiso
- **WHEN** se controlan los permisos que pide la APK
- **THEN** están los dos aceptados y ningún permiso más, tampoco el de internet

#### Scenario: Un permiso nuevo
- **WHEN** la app pasa a pedir un permiso que no está aceptado
- **THEN** el control falla y nombra el permiso

Tested by: `app/src/test/java/xoom/frame/LimitsTest.java` › `asksOnlyForAcceptedPermissions`, `rejectsANewPermission`
