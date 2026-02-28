package com.example.s3_client

import com.amazonaws.auth.BasicAWSCredentials
import com.amazonaws.regions.Region
import com.amazonaws.regions.Regions
import com.amazonaws.services.s3.AmazonS3Client
import com.amazonaws.services.s3.model.ListObjectsV2Request

data class S3Config(
    val endpoint: String,
    val region: String,
    val bucketName: String,
    val accessKey: String,
    val secretKey: String
)

sealed class S3Entry {
    data class Folder(val name: String, val prefix: String) : S3Entry()
    data class Object(val name: String, val key: String) : S3Entry()
}

class S3Repository(private val config: S3Config) {

    private val s3Client: AmazonS3Client by lazy {
        val credentials = BasicAWSCredentials(config.accessKey, config.secretKey)
        val region = runCatching { Regions.fromName(config.region) }.getOrDefault(Regions.US_EAST_1)
        AmazonS3Client(credentials, Region.getRegion(region)).also { client ->
            if (config.endpoint.isNotBlank()) {
                client.endpoint = config.endpoint
            }
        }
    }

    fun listEntries(prefix: String): List<S3Entry> {
        val request = ListObjectsV2Request()
            .withBucketName(config.bucketName)
            .withDelimiter("/")
            .withPrefix(prefix)

        val result = s3Client.listObjectsV2(request)
        val entries = mutableListOf<S3Entry>()

        result.commonPrefixes.forEach { commonPrefix ->
            val folderName = commonPrefix
                .removePrefix(prefix)
                .trimEnd('/')
            entries.add(S3Entry.Folder(folderName, commonPrefix))
        }

        result.objectSummaries
            .filter { it.key != prefix }
            .forEach { summary ->
                val objectName = summary.key.removePrefix(prefix)
                entries.add(S3Entry.Object(objectName, summary.key))
            }

        return entries
    }
}
