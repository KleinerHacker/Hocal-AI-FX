---
name: java-tls-certificate
description: Fix SSLHandshakeException / "PKIX path building failed" in a JVM build by importing the intercepting proxy's or antivirus's root CA into the JDK truststore.
---

# Java TLS Certificate Problems

## Symptom and cause

* A JVM build (Gradle, ...) cannot download anything and fails with
  `javax.net.ssl.SSLHandshakeException: (certificate_unknown) PKIX path building failed: ...
  unable to find valid certification path to requested target`
  * Secondary symptoms are the same cause: `Could not resolve all dependencies for configuration ...`, and a
    configuration-cache error mentioning `ValidatorException.cert accessible` (Gradle failing to *serialise* the
    TLS exception)
  * `--offline` does not help unless the artifact already sits in the local cache
* Something between the JVM and the server terminates TLS and re-issues the certificate with its own root CA: a
  corporate proxy or an antivirus with "web/SSL scanning" (Norton, Kaspersky, ESET, ...). The browser works
  because the OS trusts that root; the JVM ships its **own** truststore (`cacerts`)

## Fix

1. **Identify the interceptor** - the `i:` (issuer) line names it; if the issuer is a real public CA, the cause
   is something else - stop here

   ```bash
   openssl s_client -showcerts -connect repo.maven.apache.org:443 \
     -servername repo.maven.apache.org </dev/null 2>/dev/null | grep -E "^ *[0-9]+ s:|^ *i:"
   ```

2. **Find the JDK the build actually uses** - it may differ from `java -version`: `./gradlew -version --console=plain`
   ("Daemon JVM")
3. **Export the root CA** from the OS store (it is already trusted there)
   * Windows (PowerShell, no elevation needed for the export; create the target directory first, `WriteAllBytes`
     does not):

     ```powershell
     Get-ChildItem -Path Cert:\LocalMachine\Root, Cert:\CurrentUser\Root -ErrorAction SilentlyContinue |
       Where-Object { $_.Subject -like "*<interceptor name>*" } | Select-Object Subject, Thumbprint, NotAfter | Format-List
     $cert = Get-Item "Cert:\LocalMachine\Root\<THUMBPRINT>"
     [System.IO.File]::WriteAllBytes("<scratchpad>\root.cer", $cert.Export('Cert'))
     ```

   * macOS: `security find-certificate -a -c "<name>" -p /Library/Keychains/System.keychain > root.pem`
   * Linux: the root usually already sits in `/usr/local/share/ca-certificates/`
4. **Back up `cacerts`, then import** - a damaged truststore breaks every JVM tool on the machine

   ```powershell
   Copy-Item "<jdk>\lib\security\cacerts" "<scratchpad>\cacerts.backup" -Force
   & "<jdk>\bin\keytool.exe" -importcert -noprompt -cacerts -storepass changeit `
       -alias <interceptor-slug>-root -file "<scratchpad>\root.cer"
   ```

   * `-cacerts` targets the default truststore of the JDK, the default password is `changeit`
   * A JDK under the user profile needs no elevation; a JDK under `C:\Program Files` does (write a script file and
     run it with `Start-Process -Verb RunAs -Wait`)
   * Repeat for every JDK involved (build JDK, IDE JDK, toolchain JDK)
5. **Restart the daemon** - a running Gradle daemon keeps the old truststore, so the next build fails
   identically: `./gradlew --stop`; then verify with a task that downloads, not just `-version`

## Alternatives, when the truststore must not be touched

* Point the JVM at a separate truststore containing the root:
  `GRADLE_OPTS="-Djavax.net.ssl.trustStore=<path> -Djavax.net.ssl.trustStorePassword=<pw>"`
* On Windows `-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT` uses the OS store directly (not with every tool)
* Run the affected task in CI, where the interception is absent
* Never disable certificate validation, and never tell the user to

## Reporting

* State plainly what was changed and where the backup is - modifying a JDK truststore is a machine-wide change
  that outlives the session
