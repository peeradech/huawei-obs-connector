package huaweiobsconnector;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLConnection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.mendix.core.Core;
import com.mendix.core.CoreException;
import com.mendix.logging.ILogNode;
import com.mendix.systemwideinterfaces.core.IContext;
import com.obs.services.ObsClient;
import com.obs.services.ObsConfiguration;
import com.obs.services.model.AccessControlList;
import com.obs.services.model.AuthTypeEnum;

import huaweiobsconnector.proxies.HuaweiConfig;
import huaweiobsconnector.proxies.ObsObject;
import huaweiobsconnector.proxies.constants.Constants;

/**
 * HuaweiHelper is Utility for connect to OBS
 * @author Peeradech W. (TBN Software Ltd.)
 *
 *
 * @see Reference: 
 * <ul>
 * <li>Documentation - https://support.huaweicloud.com/intl/en-us/sdk-java-devg-obs/obs_21_0001.html</li>
 * <li>Error - https://support.huaweicloud.com/intl/en-us/sdk-java-devg-obs/obs_21_2002.html</li>
 * </ul>
 */
public class HuaweiHelper
{
	
	public final static ILogNode LOGGER = Core.getLogger(Constants.getLogNode());
	public final static String ENDPOINT_PREFIX = "obs";
	/** OBS returns at most 1000 keys per ListObjects request. */
	public final static int MAX_KEYS_PER_REQUEST = 1000;
	public final static String ENDPOINT_SUFFIX = Constants.getDomainName();
	
	/** One ObsClient per configuration (ObsClient is thread-safe; the SDK recommends reusing a single instance). */
	private static final Map<Long, CachedClient> obsCache = new ConcurrentHashMap<>();

	private static AuthTypeEnum authType = AuthTypeEnum.OBS;

	/** A cached client plus the fingerprint of the settings it was built with. */
	private static final class CachedClient {
		final String fingerprint;
		final ObsClient client;
		CachedClient(String fingerprint, ObsClient client) {
			this.fingerprint = fingerprint;
			this.client = client;
		}
	}

	public static ObsClient GetStsClient(HuaweiConfig config) throws CoreException {
		if (config.getSelectedRegion() == null)
			throw new CoreException("No region selected for OBS configuration '" + config.getIdentifier() + "'.");

		final String endpoint = config.getSelectedRegion().getEndpoint();
		final String accessKey = config.getAccessKey();
		final String secretKey = config.getSecretKey();
		final String fingerprint = sha256(String.join("\n", String.valueOf(accessKey), String.valueOf(secretKey), String.valueOf(endpoint)));
		final long configId = config.getMendixObject().getId().toLong();

		CachedClient cached = obsCache.compute(configId, (id, current) -> {
			if (current != null && current.fingerprint.equals(fingerprint))
				return current;
			// Credentials or region changed (or first use): replace the client and release the old one.
			if (current != null)
				closeQuietly(current.client);
			ObsConfiguration obsConfig = new ObsConfiguration();
			obsConfig.setEndPoint(endpoint);
			obsConfig.setAuthType(authType);
			return new CachedClient(fingerprint, new ObsClient(accessKey, secretKey, obsConfig));
		});
		return cached.client;
	}

	/** Closes and forgets the cached client of a configuration, e.g. when the configuration is deleted. */
	public static void evictClient(HuaweiConfig config) {
		if (config == null) return;
		CachedClient removed = obsCache.remove(config.getMendixObject().getId().toLong());
		if (removed != null)
			closeQuietly(removed.client);
	}

	private static void closeQuietly(ObsClient client) {
		try {
			client.close();
		} catch (Exception e) {
			LOGGER.warn("Failed to close ObsClient: " + e.getMessage());
		}
	}

	private static String sha256(String value) {
		try {
			byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return java.util.HexFormat.of().formatHex(digest);
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public static ObsObject getMxObsObject(IContext context, com.obs.services.model.ObsObject obj, String bucket) {
		ObsObject mxObsObject = new ObsObject(context);
		mxObsObject.setBucket(bucket);
		mxObsObject.setKey(obj.getObjectKey());
		Long size = obj.getMetadata().getContentLength();
		mxObsObject.setSize(size);
		mxObsObject.setSizeLabel(formatSize(size));
		mxObsObject.setLastChanged(obj.getMetadata().getLastModified());
		if (obj.getMetadata().getObjectStorageClass() != null)
			mxObsObject.setStorageClass(obj.getMetadata().getObjectStorageClass().name());
		return mxObsObject;
	}
	
	/**
	 * Marker for the next ListObjects page: NextMarker from the response, else the last key of the page.
	 * Returns null when the listing is complete or would not advance (protects against endless loops).
	 */
	public static String nextMarker(com.obs.services.model.ObjectListing listing, String lastKey, String currentMarker) {
		if (!listing.isTruncated())
			return null;
		String next = listing.getNextMarker();
		if (next == null || next.isEmpty())
			next = lastKey;
		if (next == null || next.isEmpty() || next.equals(currentMarker)) {
			LOGGER.warn("ListObjects: listing is truncated but no next marker is available; stopping pagination.");
			return null;
		}
		return next;
	}

	/** OBS multipart limits: at most 10,000 parts, each part 100 KB to 5 GB. */
	public static final long MIN_PART_SIZE = 100L * 1024;
	public static final long MAX_PART_SIZE = 5L * 1024 * 1024 * 1024;
	public static final long DEFAULT_PART_SIZE = 9L * 1024 * 1024;
	public static final int MAX_PARTS = 10000;

	/**
	 * Part size in bytes for uploadFile. A positive partSizeMB is used as given (clamped to the OBS limits);
	 * otherwise it is at least 9 MB and large enough that the file fits in 10,000 parts.
	 */
	public static long resolvePartSize(Long partSizeMB, long fileSize) {
		long partSize;
		if (partSizeMB != null && partSizeMB > 0) {
			partSize = partSizeMB * 1024 * 1024;
		} else {
			long minForPartCount = (fileSize + MAX_PARTS - 1) / MAX_PARTS;
			partSize = Math.max(DEFAULT_PART_SIZE, minForPartCount);
		}
		if ((fileSize + partSize - 1) / partSize > MAX_PARTS)
			partSize = (fileSize + MAX_PARTS - 1) / MAX_PARTS;
		return Math.max(MIN_PART_SIZE, Math.min(MAX_PART_SIZE, partSize));
	}

	/** Human readable size, e.g. 1.4 MB. */
	public static String formatSize(Long bytes) {
		if (bytes == null) return "";
		if (bytes < 1024) return bytes + " B";
		final String[] units = {"KB", "MB", "GB", "TB", "PB"};
		double value = bytes;
		int unit = -1;
		while (value >= 1024 && unit < units.length - 1) {
			value /= 1024;
			unit++;
		}
		return String.format(java.util.Locale.ROOT, "%.1f %s", value, units[unit]);
	}

	public static String getFilenameFromKey(String key) {
		int lastIndex = key.lastIndexOf('/');
		if (lastIndex != -1) {
			return key.substring(key.lastIndexOf('/'));
		} else {
			return key;
		}
	}
	
	public static String getEndpoint(String region) {
		return new StringBuilder().append(ENDPOINT_PREFIX)
				.append(region)
				.append(".")
				.append(ENDPOINT_SUFFIX).toString();
	}
	
	public static final String DEFAULT_MIME_TYPE = "application/octet-stream";

	/**
	 * Resolve the MIME type of a file using the JDK only (no third-party library).
	 * The file name (extension) is tried first, then the content signature.
	 */
	public static String getMimeType(String fileName, InputStream ins) throws IOException
	{
		String mimeType = null;
		if (fileName != null && !fileName.isBlank())
			mimeType = URLConnection.guessContentTypeFromName(fileName.toLowerCase());

		if (mimeType == null && ins != null) {
			try (InputStream in = ins.markSupported() ? ins : new BufferedInputStream(ins)) {
				mimeType = URLConnection.guessContentTypeFromStream(in);
			}
		}

		return mimeType != null ? mimeType : DEFAULT_MIME_TYPE;
	}

	public static AccessControlList getACL(huaweiobsconnector.proxies.AccessControlList acl) {
		switch (acl) {
		case REST_CANNED_PRIVATE:
			return AccessControlList.REST_CANNED_PRIVATE;
		case REST_CANNED_PUBLIC_READ:
			return AccessControlList.REST_CANNED_PUBLIC_READ;
		case REST_CANNED_PUBLIC_READ_WRITE:
			return AccessControlList.REST_CANNED_PUBLIC_READ_WRITE;
		case REST_CANNED_PUBLIC_READ_DELIVERED:
			return AccessControlList.REST_CANNED_PUBLIC_READ_DELIVERED;
		case REST_CANNED_PUBLIC_READ_WRITE_DELIVERED:
			return AccessControlList.REST_CANNED_PUBLIC_READ_WRITE_DELIVERED;
		case REST_CANNED_AUTHENTICATED_READ:
			return AccessControlList.REST_CANNED_AUTHENTICATED_READ;
		case REST_CANNED_BUCKET_OWNER_READ:
			return AccessControlList.REST_CANNED_BUCKET_OWNER_READ;
		case REST_CANNED_BUCKET_OWNER_FULL_CONTROL:
			return AccessControlList.REST_CANNED_BUCKET_OWNER_FULL_CONTROL;
		case REST_CANNED_LOG_DELIVERY_WRITE:
			return AccessControlList.REST_CANNED_LOG_DELIVERY_WRITE;
		default:
			return null;
		}
	}
	
	public static void printConfig(HuaweiConfig config) {
		HuaweiHelper.LOGGER.trace(String.format("API Credential: Identifier = %s, AccessKey = %s, SecretKey = ****", config.getIdentifier(), config.getAccessKey()));
	}
}