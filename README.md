# Huawei OBS Connector
This module is connector of Object Storage Service (OBS) on Huawei Cloud.

## Description
The Huawei OBS Connector provides an easy to way to use Object Storage Service (OBS) inside your Mendix application.

## Prerequisites 
The following prerequisites are required to use the Object Storage Service (OBS):

### **Huawei Cloud**
To use Object Storage Service (OBS) you must have an account on Huawei Cloud. The Object Storage Service (OBS) is a stable, secure, efficient, and easy-to-use cloud storage service that is scalable and compatible, allowing storage of any amount of unstructured data in any format. 

#### **Console**
OBS Console is a web-based GUI. Through the console, you can perform operations on OBS resources directly.

#### **SDK**
OBS provides software development kits (SDKs) in languages such as Java and provides abundant code examples to facilitate your secondary development.

**SDK Reference**

- [SDK Overview](https://support.huaweicloud.com/intl/en-us/sdkreference-obs/obs_02_0001.html?utm_source=cce_Growth_map&utm_medium=display&utm_campaign=help_center&utm_content=Growth_map)
- [Java SDK Example Programs](https://support.huaweicloud.com/intl/en-us/sdk-java-devg-obs/obs_21_0002.html)

#### **Purchase**
Learn the OBS billing mode and pricing details. You can purchase resources in pay-per-use billing mode, or purchase a resource package as required [Link](https://support.huaweicloud.com/intl/en-us/qs-obs/obs_qs_0000.html?utm_source=cce_Growth_map&utm_medium=display&utm_campaign=help_center&utm_content=Growth_map).

#### **Obtainting Access Keys (AK and SK)**
- [Link](https://support.huaweicloud.com/intl/en-us/qs-obs/obs_qs_0005.html?utm_source=cce_Growth_map&utm_medium=display&utm_campaign=help_center&utm_content=Growth_map)

## Compatibility
| Mendix version | Package | Java libraries |
|---|---|---|
| 10.24.16+ (LTS) | `release/HuaweiOBSConnector_mx10_v3.2.0.mpk` | Managed Java dependency (`com.huaweicloud:esdk-obs-java-bundle:3.26.9`), resolved by Studio Pro into `vendorlib/` |
| 9.x | `release/HuaweiOBSConnector_mx9_v2.0.4.mpk` | Jars in `userlib/` (`.RequiredLib`) |
| 8.x / 7.x | `release/HuaweiOBSConnector_mx8_*.mpk`, `_mx7_*.mpk` | Jars in `userlib/` |

## Installation and Configuration
1. Import the connector module (`.mpk`) into your app (Mendix 10.24.16 or later for v3.x).
2. Studio Pro resolves the module's managed Java dependency automatically (declared in the module's *Settings ▸ Java Dependencies*, downloaded into `vendorlib/`). No jars need to be copied to `userlib`.
3. Add the `HuaweiOBSConnector.Config_Overview` page to navigation and assign the module roles (`Administrator` for configuration and upload/delete, `ReadOnly` for browsing).
4. Create a connection with your `Access Key / Secret Key`, pick or add a region (see the [endpoint reference](https://developer.huaweicloud.com/intl/en-us/endpoint?OBS)) and click **Test connection**.

### Upgrading from v2.x (Mendix 9)
- Remove the old jars from `userlib/` that are marked `*.HuaweiOBSConnector.RequiredLib` (`esdk-obs-java-bundle-*.jar`, `jmimemagic-*.jar`, `log4j-api-*.jar`, `log4j-core-*.jar`) together with their `.RequiredLib` files, to avoid duplicate classes.
- `jmimemagic` and `commons-io` are no longer used: the MIME type is detected with the JDK.
- Java 11 is not supported by Mendix 10.24; set *App Settings ▸ Runtime ▸ Java version* to Java 17 or 21 (the test app uses Java 21).

## Dependencies
- Managed Java dependency: `com.huaweicloud:esdk-obs-java-bundle:3.26.9` (brings `log4j-api` / `log4j-core` transitively)
- UI pages (not bundled in the package, present in every Mendix 10.24 app created from the standard template):
  - Atlas Core 3 (`Atlas_Core.Atlas_Default`, `Atlas_Core.PopupLayout`)
  - Data Widgets ≥ 3.0.0 (Data grid 2 + Text filter)
  - Combo box ≥ 2.4.3
  - Image ≥ 1.4.3

## Features
- ListBuckets - List of Buckets
- ListPrefixes - List of Prefixes
- ListObjects - List of Objects
- PutObject - Upload file to OBS (single request, up to 5 GB)
- UploadLargeObject - Upload large files (including > 5 GB) with resumable multipart upload (`uploadFile`). The file is first copied to the runtime temp directory, so the server needs **free temp space ≥ the file size**. On failure the temp and checkpoint files are kept; calling it again with the same FileDocument and key resumes the upload
- GetObject - Get file from OBS
- DeleteObject - Delete file from OBS
- ValidateConnection - Test the credentials and endpoint of a configuration
- GenerateSignedUrl - Create a temporary signed URL to download (GET) or upload (PUT) an object directly from/to OBS without credentials. Validity is set per call; the Explorer's **Share link** uses the constant `SignedUrlExpirySeconds` (default 3600 seconds)

## Release notes
### v3.2.0 (Mendix 10.24)
- New: `UploadLargeObject` Java action for files above 5 GB (resumable multipart upload with checkpoint; part size calculated automatically within the OBS 10,000-part limit).
- New constants: `LargeUploadThresholdMB` (default 100 — the Explorer uses `UploadLargeObject` above this size) and `UploadTaskNum` (default 5 parallel parts).
- The Explorer upload pop-up accepts files up to 10 GB.

### v3.1.2 (Mendix 10.24)
- Deleting a `HuaweiConfig` now closes and removes its cached OBS client (after-delete event `ADe_HuaweiConfig` → Java action `EvictClient`), whichever way it is deleted.

### v3.1.1 (Mendix 10.24)
- `PutObject` sends the ACL with the upload only (removed the extra `setObjectAcl` call, which failed when no ACL was given).
- Upload and download streams are now closed after use.
- One OBS client per configuration: when its access key, secret key or region change, the old client is closed and replaced.
- `PutObject` errors log the HTTP status, OBS error code and request id.

### v3.1.0 (Mendix 10.24)
- Fixed: `ListObjects` used the prefix as delimiter, so prefix filtering did not work; it now filters by prefix.
- Fixed: `ListObjects` / `ListPrefixes` did not page with markers — a bucket with more than 1000 objects looped forever. Both now page through all results; `maxObjects` is the total number of objects returned (empty or 0 = no limit).
- New: `GenerateSignedUrl` Java action, `SignedUrlMethod` enumeration, `SignedUrlExpirySeconds` constant and a **Share link** button in the Explorer.

### v3.0.0 (Mendix 10.24)
- Upgraded to Mendix 10.24.16 LTS / Java 21.
- Replaced `userlib` jars with a managed Java dependency (`esdk-obs-java-bundle` 3.26.9).
- Removed the `jmimemagic` and `commons-io` dependencies (JDK MIME detection).
- Redesigned UI: connection overview with Data grid 2, connection form with region combo box, masked secret key and **Test connection**, and a new explorer (buckets, folders, object list with size/date, download, delete, upload).
- Upload pop-up lets you choose the object key/folder and the access control (default **private**; previously uploads were always public-read). A key ending with `/` is a folder (file name appended); any other key is used as the full object key.
- The OBS client cache is refreshed when the access key, secret key or region of a configuration change.
- The secret key is no longer written to the trace log.

![Toolbox](https://github.com/peeradech/huawei-obs-connector/blob/e1736d520538be745e8c7646f07492904dc62be8/SCREENCAPTURE/SS_01_Toolbox.png)
## Know issues
- 