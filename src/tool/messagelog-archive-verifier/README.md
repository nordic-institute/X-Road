## Messagelog archive verifier

This code verifies the correctness of the hash chain related to the log archive. It calculates the ASiC container hashes in the log archive (zip) file and compares them with the hashes in the linking info file.

If there are previous archived files, the script also takes into consideration the last hash step result of the previous archive file.

## Download

Pre-built releases are published to the NIIS Artifactory instead of being bundled with the Security Server:

https://artifactory.niis.org/artifactory/xroad-maven-snapshots/org/niis/xroad/messagelog-archive-verifier/8.0.0-rc1-SNAPSHOT/

The X-Road 8.0.0-rc1 release candidate is published as a snapshot version. The downloaded file name contains a build timestamp, for example `messagelog-archive-verifier-8.0.0-rc1-20261218.125038-1.jar`. Use this full file name in place of `messagelog-archive-verifier-<version>.jar` in the command below.

To use the script, make sure you have the matching Java version installed.

The script can be invoked using the following command:

```
java -jar messagelog-archive-verifier-<version>.jar <pathToArchiveFile.zip> <(lastHashStepResult) or (-f) or (--first)>
```

**NB!** If the value of the second argument is `-f` or `--first` (both case insensitive), it is assumed that the first archive file in the chain is being verified, and no previous hash steps have been calculated.

The standard output of the script is the result of the last hash step of the archive file.
