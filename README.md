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
| 10.24.16+ (LTS) | `release/HuaweiOBSConnector_mx10_v4.0.1.mpk` | Managed Java dependencies (`com.huaweicloud:esdk-obs-java:3.26.9` with `jackson-core`/`jackson-databind` 2.21.10, `jackson-annotations` 2.21 and `log4j-api`/`log4j-core` 2.25.6), resolved by Studio Pro into `vendorlib/` |
| 9.x | Marketplace 3.0.1 (`release/HuaweiOBSConnector_mx9_v2.0.x.mpk` in this repo) | Jars in `userlib/` (`.RequiredLib`) |
| 8.x / 7.x | `release/HuaweiOBSConnector_mx8_*.mpk`, `_mx7_*.mpk` | Jars in `userlib/` |

## Installation and Configuration
1. Import the connector module (`.mpk`) into your app (Mendix 10.24.16 or later for v4.x).
2. Studio Pro resolves the module's managed Java dependency automatically (declared in the module's *Settings ▸ Java Dependencies*, downloaded into `vendorlib/`). No jars need to be copied to `userlib`.
3. Add the `HuaweiOBSConnector.Config_Overview` page to navigation and assign the module roles (`Administrator` for configuration and upload/delete, `ReadOnly` for browsing).
4. Create a connection with your `Access Key / Secret Key`, pick or add a region (see the [endpoint reference](https://developer.huaweicloud.com/intl/en-us/endpoint?OBS)) and click **Test connection**.

### Upgrading from the Mendix 9 version (Marketplace 3.0.x / repo v2.x)
- Remove the old jars from `userlib/` that are marked `*.HuaweiOBSConnector.RequiredLib` (`esdk-obs-java-bundle-*.jar`, `jmimemagic-*.jar`, `log4j-api-*.jar`, `log4j-core-*.jar`) together with their `.RequiredLib` files, to avoid duplicate classes.
- `jmimemagic` and `commons-io` are no longer used: the MIME type is detected with the JDK.
- Java 11 is not supported by Mendix 10.24; set *App Settings ▸ Runtime ▸ Java version* to Java 17 or 21 (the test app uses Java 21).
- The pages were rebuilt. If you copied or changed the module's pages, re-apply your changes after the upgrade. `Region_NewEdit` now takes a second parameter, `HuaweiConfig`.

## Dependencies
- Managed Java dependencies: `com.huaweicloud:esdk-obs-java:3.26.9` with `jackson-core`/`jackson-databind` 2.21.10, `jackson-annotations` 2.21 and `log4j-api`/`log4j-core` 2.25.6. The SDK also brings `okhttp`, `okio` and `kotlin-stdlib` transitively. The unshaded SDK is used instead of `esdk-obs-java-bundle` so that jackson can be kept up to date (the bundle embeds its own copy).
- UI pages (not bundled in the package, present in every Mendix 10.24 app created from the standard template):
  - Atlas Core 3 (`Atlas_Core.Atlas_Default`, `Atlas_Core.PopupLayout`)
  - Data Widgets ≥ 3.0.0 (Data grid 2 + Text filter)
  - Combo box ≥ 2.4.3
  - Image ≥ 1.4.3

## Features
### Java actions
- ListBuckets - List of Buckets
- ListPrefixes - List of Prefixes
- ListObjects - List of Objects
- PutObject - Upload file to OBS (single request, up to 5 GB)
- UploadLargeObject - Upload large files (including > 5 GB) with resumable multipart upload (`uploadFile`). The file is first copied to the runtime temp directory, so the server needs **free temp space ≥ the file size**. On failure the temp and checkpoint files are kept; calling it again with the same FileDocument and key resumes the upload
- GetObject - Get file from OBS
- DeleteObject - Delete file from OBS
- ValidateConnection - Test the credentials and endpoint of a configuration
- GenerateSignedUrl - Create a temporary signed URL to download (GET) or upload (PUT) an object directly from/to OBS without credentials. Validity is set per call; the Explorer's **Share link** uses the constant `SignedUrlExpirySeconds` (default 3600 seconds)

### JavaScript actions
- JS_CopyToClipboard - Copy a text to the clipboard and show a short toast message
- JS_OpenUrl - Open a URL in a new browser tab

### Pages (OBS Explorer)
- `Config_Overview` - Connections: create, edit, test and delete connections; open the explorer
- `HuaweiConfig_NewEdit` / `Region_NewEdit` - Connection form with credentials and region; a new region is selected automatically
- `Explorer_Overview` - Browse buckets, filter by prefix, open folders, and upload, download, share (signed URL) and delete objects. Files above `LargeUploadThresholdMB` are uploaded with `UploadLargeObject`
- `SignedUrl_View` - Share link with **Copy link** and **Download via link**. OBS always serves objects from the default bucket domain as a download (`Content-Disposition: attachment`), so links do not preview in the browser

### Constants
| Constant | Default | Purpose |
|---|---|---|
| `SignedUrlExpirySeconds` | 3600 | Validity of the Explorer's share links |
| `LargeUploadThresholdMB` | 100 | Above this size the Explorer uses `UploadLargeObject` |
| `UploadTaskNum` | 5 | Parallel parts for `UploadLargeObject` |
| `DomainName` | myhuaweicloud.com | Domain used to build endpoints from a region ID |
| `LogNode` | HuaweiOBS | Log node name used by the Java actions |

### Module roles
- `Administrator` - Manage connections and regions; upload and delete objects
- `ReadOnly` - Browse buckets and objects, download, share links

## Release notes
### v4.0.1 (Mendix 10.24) — security update
- Replaced `esdk-obs-java-bundle` 3.26.9 with the unshaded `esdk-obs-java` 3.26.9 (same SDK version), so its jackson can be upgraded.
- Declared `jackson-core` / `jackson-databind` 2.21.10, `jackson-annotations` 2.21 and `log4j-api` / `log4j-core` 2.25.6.
- Fixes the 8 known vulnerabilities left in 4.0.0: CVE-2026-68497, CVE-2026-89407, CVE-2026-89425, CVE-2026-91776, CVE-2026-91777, CVE-2026-19032, CVE-2026-83557 (jackson) and CVE-2026-49844 (log4j-api). A Trivy scan of the resolved jars reports none.
- No model, page or API changes. When upgrading from 4.0.0, let Studio Pro synchronize the Java dependencies (it removes the old bundle jar from `vendorlib/`).

### v4.0.0 (Mendix 10.24) — Marketplace release
Published to the Marketplace as 4.0.0, because 3.0.x is the Mendix 9 line there. It contains everything in the internal builds 3.0.0–3.3.0 below.

### v3.3.0 (Mendix 10.24)
- Redesigned UI with the module's own styles (`themesource/huaweiobsconnector/web/main.scss`, all classes prefixed `obs-`). No new Marketplace widgets are needed.
  - Connections: compact header, one search on the connection name, region badge, and icon-only Test/Edit/Delete buttons with tooltips.
  - Connection form: Credentials and Region sections; Test connection on the left, Cancel/Save on the right.
  - Explorer: header with a back link and a region badge; a scrolling bucket list with a count and the selected bucket highlighted; a search box with its icon inside the field; folders as chips; an object table with a storage-class badge, date and time, evenly spaced action icons and an object count.
  - Upload and Share link pop-ups restyled. Share link has **Copy link** (copies the URL and shows a short toast) and **Download via link**.
- New JavaScript actions `JS_CopyToClipboard` and `JS_OpenUrl`, used by the nanoflows `ACT_SignedUrl_Copy` and `ACT_SignedUrl_Open`.
- `Explorer` (non-persistent) has new attributes `BucketCount` and `ObjectCount`.
- Upload and delete no longer show a blocking success message; the list refreshes instead. Errors are still shown.
- Note: OBS always serves objects from the default bucket domain with `Content-Disposition: attachment`, even when `response-content-disposition=inline` is requested, so signed links download the file rather than preview it.

### v3.2.1 (Mendix 10.24)
- Connection form: a region created with **New region** is selected on the connection straight away. `Region_NewEdit` now takes the `HuaweiConfig` as a second parameter; it is saved by `ACT_Region_SaveAndSelect` and opened by `ACT_HuaweiConfig_NewRegion`.
- The `AccessControlList` enumeration has readable captions (Private, Public read, …). Enumeration values are unchanged.
- Explorer: the Folders panel refreshes after an upload or a delete, and no longer shows an empty root entry (use **Clear** to go back to the bucket root). The `ListPrefixes` Java action is unchanged.
- Upload pop-up: the File label sits above the field, like the other fields.
- Tested end to end against a real OBS bucket: test connection, upload (single and multipart), list, download, delete.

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