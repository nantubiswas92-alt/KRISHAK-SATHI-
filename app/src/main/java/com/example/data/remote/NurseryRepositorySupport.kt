package com.example.data.remote

import com.example.data.model.NurseryOrder
import com.example.data.model.NurseryOrderItem
import com.example.data.model.NurseryProduct
import com.example.data.model.NurseryProductCategory
import com.google.firebase.firestore.DocumentSnapshot
import org.json.JSONArray
import org.json.JSONObject

internal object NurseryRepositorySupport {

    fun sanitizeImagesForCloud(images: List<String>): List<String> {
        return images
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("content://") && !it.startsWith("file://") }
    }

    fun productToFirestoreMap(p: NurseryProduct, fallbackSellerUid: String): HashMap<String, Any> {
        val cloudImages = sanitizeImagesForCloud(p.images)
        val map = hashMapOf<String, Any>(
            "nurseryId" to p.nurseryId,
            "nurseryName" to p.nurseryName,
            "sellerUserId" to p.sellerUserId.ifBlank { fallbackSellerUid },
            "productName" to p.productName,
            "category" to p.category,
            "variety" to p.variety,
            "plantAge" to p.plantAge,
            "images" to cloudImages,
            "description" to p.description,
            "regularPrice" to p.regularPrice,
            "availableStock" to p.availableStock,
            "reservedStock" to p.reservedStock,
            "plantSize" to p.plantSize,
            "plantType" to p.plantType,
            "plantCareInstructions" to p.plantCareInstructions,
            "deliveryCharge" to p.deliveryCharge,
            "deliveryAvailable" to p.deliveryAvailable,
            "deliveryRadiusKm" to p.deliveryRadiusKm,
            "serviceAreasCsv" to p.serviceAreasCsv,
            "productLocation" to p.productLocation,
            "isApproved" to p.isApproved,
            "status" to p.status,
            "linkedPlantId" to p.linkedPlantId,
            "createdAtMillis" to p.createdAtMillis,
            "updatedAtMillis" to p.updatedAtMillis
        )
        if (p.discountPrice != null && p.discountPrice > 0.0 && p.discountPrice <= p.regularPrice) {
            map["discountPrice"] = p.discountPrice
        }
        if (p.lastOrderId.isNotBlank()) {
            map["lastOrderId"] = p.lastOrderId
        }
        return map
    }

    fun orderToFirestoreMap(o: NurseryOrder, fallbackCustomerUid: String): HashMap<String, Any> {
        val serializedItems = o.items.map { item ->
            hashMapOf<String, Any>(
                "productId" to item.productId,
                "productName" to item.productName,
                "category" to item.category,
                "quantity" to item.quantity,
                "unitPrice" to item.unitPrice,
                "totalPrice" to item.totalPrice
            )
        }
        val map = hashMapOf<String, Any>(
            "orderNumber" to o.orderNumber,
            "nurseryId" to o.nurseryId,
            "nurseryName" to o.nurseryName,
            "sellerUserId" to o.sellerUserId,
            "customerId" to o.customerId.ifBlank { fallbackCustomerUid },
            "customerName" to o.customerName,
            "customerPhone" to o.customerPhone,
            "deliveryAddress" to o.deliveryAddress.ifBlank { "Self-Pickup at Nursery" },
            "fulfillmentMode" to o.fulfillmentMode,
            "items" to serializedItems,
            "subtotalAmount" to o.subtotalAmount,
            "deliveryCharge" to o.deliveryCharge,
            "totalAmount" to o.totalAmount,
            "status" to o.status,
            "paymentMethod" to o.paymentMethod,
            "paymentStatus" to o.paymentStatus,
            "deliveryPartnerId" to o.deliveryPartnerId,
            "deliveryPartnerName" to o.deliveryPartnerName,
            "deliveryPartnerPhone" to o.deliveryPartnerPhone,
            "deliveryAssignmentStatus" to o.deliveryAssignmentStatus,
            "deliveryOtpHash" to o.deliveryOtpHash,
            "notes" to o.notes,
            "createdDateMillis" to o.orderDateMillis,
            "orderDateMillis" to o.orderDateMillis,
            "updatedDateMillis" to o.updatedDateMillis
        )
        if (o.customerLatitude != null) map["customerLatitude"] = o.customerLatitude
        if (o.customerLongitude != null) map["customerLongitude"] = o.customerLongitude
        if (o.nurseryLatitude != null) map["nurseryLatitude"] = o.nurseryLatitude
        if (o.nurseryLongitude != null) map["nurseryLongitude"] = o.nurseryLongitude
        return map
    }

    fun docToProduct(doc: DocumentSnapshot): NurseryProduct? {
        val id = doc.id.takeIf { it.isNotBlank() } ?: return null
        val name = doc.getString("productName")?.takeIf { it.isNotBlank() } ?: return null
        val imgs = (doc.get("images") as? List<*>)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotBlank() && !it.startsWith("content://") && !it.startsWith("file://") }
            ?: emptyList()
        val rawDiscount = doc.getDouble("discountPrice")?.takeIf { it > 0.0 }
        return NurseryProduct(
            id = id,
            nurseryId = doc.getString("nurseryId").orEmpty(),
            nurseryName = doc.getString("nurseryName").orEmpty(),
            sellerUserId = doc.getString("sellerUserId").orEmpty(),
            productName = name,
            category = doc.getString("category") ?: NurseryProductCategory.FRUIT_PLANTS.code,
            variety = doc.getString("variety").orEmpty(),
            plantAge = doc.getString("plantAge").orEmpty(),
            images = imgs,
            description = doc.getString("description").orEmpty(),
            regularPrice = (doc.get("regularPrice") as? Number)?.toDouble() ?: 0.0,
            discountPrice = rawDiscount,
            availableStock = (doc.get("availableStock") as? Number)?.toInt() ?: 0,
            reservedStock = (doc.get("reservedStock") as? Number)?.toInt() ?: 0,
            plantSize = doc.getString("plantSize") ?: "1-2 ft",
            plantType = doc.getString("plantType") ?: "Grafted",
            plantCareInstructions = doc.getString("plantCareInstructions").orEmpty(),
            deliveryCharge = (doc.get("deliveryCharge") as? Number)?.toDouble() ?: 0.0,
            deliveryAvailable = doc.getBoolean("deliveryAvailable") ?: true,
            deliveryRadiusKm = (doc.get("deliveryRadiusKm") as? Number)?.toInt() ?: 30,
            serviceAreasCsv = doc.getString("serviceAreasCsv").orEmpty(),
            productLocation = doc.getString("productLocation").orEmpty(),
            isApproved = doc.getBoolean("isApproved") ?: true,
            status = doc.getString("status") ?: "ACTIVE",
            lastOrderId = doc.getString("lastOrderId").orEmpty(),
            linkedPlantId = doc.getString("linkedPlantId").orEmpty(),
            createdAtMillis = (doc.get("createdAtMillis") as? Number)?.toLong() ?: System.currentTimeMillis(),
            updatedAtMillis = (doc.get("updatedAtMillis") as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    fun docToOrder(doc: DocumentSnapshot): NurseryOrder? {
        val id = doc.id.takeIf { it.isNotBlank() } ?: return null
        val rawItems = (doc.get("items") as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val qty = (m["quantity"] as? Number)?.toInt() ?: 1
            val price = (m["unitPrice"] as? Number)?.toDouble() ?: 0.0
            NurseryOrderItem(
                productId = m["productId"]?.toString().orEmpty(),
                productName = m["productName"]?.toString().orEmpty(),
                category = m["category"]?.toString().orEmpty(),
                quantity = qty,
                unitPrice = price,
                totalPrice = (m["totalPrice"] as? Number)?.toDouble() ?: (qty * price)
            )
        } ?: emptyList()
        val subtotal = (doc.get("subtotalAmount") as? Number)?.toDouble()
            ?: rawItems.sumOf { it.totalPrice }
        val delivFee = (doc.get("deliveryCharge") as? Number)?.toDouble() ?: 0.0
        val total = (doc.get("totalAmount") as? Number)?.toDouble() ?: (subtotal + delivFee)
        return NurseryOrder(
            id = id,
            orderNumber = doc.getString("orderNumber") ?: id,
            nurseryId = doc.getString("nurseryId").orEmpty(),
            nurseryName = doc.getString("nurseryName").orEmpty(),
            sellerUserId = doc.getString("sellerUserId").orEmpty(),
            customerId = doc.getString("customerId").orEmpty(),
            customerName = doc.getString("customerName").orEmpty(),
            customerPhone = doc.getString("customerPhone").orEmpty(),
            deliveryAddress = doc.getString("deliveryAddress").orEmpty(),
            fulfillmentMode = doc.getString("fulfillmentMode") ?: "HOME_DELIVERY",
            items = rawItems,
            subtotalAmount = subtotal,
            deliveryCharge = delivFee,
            totalAmount = total,
            status = doc.getString("status") ?: "ORDER_PLACED",
            paymentMethod = doc.getString("paymentMethod") ?: "CASH_ON_DELIVERY",
            paymentStatus = doc.getString("paymentStatus") ?: "COD_PENDING",
            deliveryPartnerId = doc.getString("deliveryPartnerId").orEmpty(),
            deliveryPartnerName = doc.getString("deliveryPartnerName").orEmpty(),
            deliveryPartnerPhone = doc.getString("deliveryPartnerPhone").orEmpty(),
            deliveryAssignmentStatus = doc.getString("deliveryAssignmentStatus") ?: "UNASSIGNED",
            deliveryOtpHash = doc.getString("deliveryOtpHash").orEmpty(),
            verifiedOtpHash = doc.getString("verifiedOtpHash").orEmpty(),
            cancellationReason = doc.getString("cancellationReason").orEmpty(),
            failureReason = doc.getString("failureReason").orEmpty(),
            disputeReason = doc.getString("disputeReason").orEmpty(),
            customerLatitude = doc.getDouble("customerLatitude"),
            customerLongitude = doc.getDouble("customerLongitude"),
            nurseryLatitude = doc.getDouble("nurseryLatitude"),
            nurseryLongitude = doc.getDouble("nurseryLongitude"),
            orderDateMillis = (doc.get("orderDateMillis") as? Number)?.toLong()
                ?: (doc.get("createdDateMillis") as? Number)?.toLong()
                ?: System.currentTimeMillis(),
            updatedDateMillis = (doc.get("updatedDateMillis") as? Number)?.toLong() ?: System.currentTimeMillis(),
            pickedUpAtMillis = (doc.get("pickedUpAtMillis") as? Number)?.toLong() ?: 0L,
            outForDeliveryAtMillis = (doc.get("outForDeliveryAtMillis") as? Number)?.toLong() ?: 0L,
            deliveredAtMillis = (doc.get("deliveredAtMillis") as? Number)?.toLong() ?: 0L,
            notes = doc.getString("notes").orEmpty()
        )
    }

    fun productToJson(p: NurseryProduct): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("nurseryId", p.nurseryId)
        put("nurseryName", p.nurseryName)
        put("sellerUserId", p.sellerUserId)
        put("productName", p.productName)
        put("category", p.category)
        put("variety", p.variety)
        put("plantAge", p.plantAge)
        put("images", JSONArray(p.images))
        put("description", p.description)
        put("regularPrice", p.regularPrice)
        if (p.discountPrice != null) put("discountPrice", p.discountPrice)
        put("availableStock", p.availableStock)
        put("reservedStock", p.reservedStock)
        put("plantSize", p.plantSize)
        put("plantType", p.plantType)
        put("plantCareInstructions", p.plantCareInstructions)
        put("deliveryCharge", p.deliveryCharge)
        put("deliveryAvailable", p.deliveryAvailable)
        put("deliveryRadiusKm", p.deliveryRadiusKm)
        put("serviceAreasCsv", p.serviceAreasCsv)
        put("productLocation", p.productLocation)
        put("isApproved", p.isApproved)
        put("status", p.status)
        put("lastOrderId", p.lastOrderId)
        put("linkedPlantId", p.linkedPlantId)
        put("createdAtMillis", p.createdAtMillis)
        put("updatedAtMillis", p.updatedAtMillis)
    }

    fun jsonToProduct(o: JSONObject): NurseryProduct {
        val imagesList = mutableListOf<String>()
        val arr = o.optJSONArray("images")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                imagesList.add(arr.getString(i))
            }
        }
        return NurseryProduct(
            id = o.optString("id", ""),
            nurseryId = o.optString("nurseryId", ""),
            nurseryName = o.optString("nurseryName", ""),
            sellerUserId = o.optString("sellerUserId", ""),
            productName = o.optString("productName", ""),
            category = o.optString("category", NurseryProductCategory.FRUIT_PLANTS.code),
            variety = o.optString("variety", ""),
            plantAge = o.optString("plantAge", ""),
            images = imagesList,
            description = o.optString("description", ""),
            regularPrice = o.optDouble("regularPrice", 0.0),
            discountPrice = if (o.has("discountPrice")) o.optDouble("discountPrice") else null,
            availableStock = o.optInt("availableStock", 10),
            reservedStock = o.optInt("reservedStock", 0),
            plantSize = o.optString("plantSize", "1-2 ft"),
            plantType = o.optString("plantType", "Grafted"),
            plantCareInstructions = o.optString("plantCareInstructions", ""),
            deliveryCharge = o.optDouble("deliveryCharge", 0.0),
            deliveryAvailable = o.optBoolean("deliveryAvailable", true),
            deliveryRadiusKm = o.optInt("deliveryRadiusKm", 30),
            serviceAreasCsv = o.optString("serviceAreasCsv", ""),
            productLocation = o.optString("productLocation", "Siliguri"),
            isApproved = o.optBoolean("isApproved", true),
            status = o.optString("status", "ACTIVE"),
            lastOrderId = o.optString("lastOrderId", ""),
            linkedPlantId = o.optString("linkedPlantId", ""),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    fun orderToJson(ord: NurseryOrder): JSONObject = JSONObject().apply {
        put("id", ord.id)
        put("orderNumber", ord.orderNumber)
        put("nurseryId", ord.nurseryId)
        put("nurseryName", ord.nurseryName)
        put("sellerUserId", ord.sellerUserId)
        put("customerId", ord.customerId)
        put("customerName", ord.customerName)
        put("customerPhone", ord.customerPhone)
        put("deliveryAddress", ord.deliveryAddress)
        put("fulfillmentMode", ord.fulfillmentMode)
        val itemsArr = JSONArray()
        for (it in ord.items) {
            itemsArr.put(JSONObject().apply {
                put("productId", it.productId)
                put("productName", it.productName)
                put("category", it.category)
                put("quantity", it.quantity)
                put("unitPrice", it.unitPrice)
                put("totalPrice", it.totalPrice)
            })
        }
        put("items", itemsArr)
        put("subtotalAmount", ord.subtotalAmount)
        put("deliveryCharge", ord.deliveryCharge)
        put("totalAmount", ord.totalAmount)
        put("status", ord.status)
        put("paymentMethod", ord.paymentMethod)
        put("paymentStatus", ord.paymentStatus)
        put("deliveryPartnerId", ord.deliveryPartnerId)
        put("deliveryPartnerName", ord.deliveryPartnerName)
        put("deliveryPartnerPhone", ord.deliveryPartnerPhone)
        put("deliveryAssignmentStatus", ord.deliveryAssignmentStatus)
        put("deliveryOtpHash", ord.deliveryOtpHash)
        put("verifiedOtpHash", ord.verifiedOtpHash)
        put("cancellationReason", ord.cancellationReason)
        put("failureReason", ord.failureReason)
        put("disputeReason", ord.disputeReason)
        if (ord.customerLatitude != null) put("customerLatitude", ord.customerLatitude)
        if (ord.customerLongitude != null) put("customerLongitude", ord.customerLongitude)
        if (ord.nurseryLatitude != null) put("nurseryLatitude", ord.nurseryLatitude)
        if (ord.nurseryLongitude != null) put("nurseryLongitude", ord.nurseryLongitude)
        put("orderDateMillis", ord.orderDateMillis)
        put("updatedDateMillis", ord.updatedDateMillis)
        put("pickedUpAtMillis", ord.pickedUpAtMillis)
        put("outForDeliveryAtMillis", ord.outForDeliveryAtMillis)
        put("deliveredAtMillis", ord.deliveredAtMillis)
        put("notes", ord.notes)
    }

    fun jsonToOrder(o: JSONObject): NurseryOrder {
        val itemsList = mutableListOf<NurseryOrderItem>()
        val arr = o.optJSONArray("items")
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val io = arr.getJSONObject(i)
                itemsList.add(
                    NurseryOrderItem(
                        productId = io.optString("productId"),
                        productName = io.optString("productName"),
                        category = io.optString("category"),
                        quantity = io.optInt("quantity", 1),
                        unitPrice = io.optDouble("unitPrice", 0.0),
                        totalPrice = io.optDouble("totalPrice", 0.0)
                    )
                )
            }
        }
        val subtotal = o.optDouble("subtotalAmount", itemsList.sumOf { it.totalPrice })
        val fee = o.optDouble("deliveryCharge", 0.0)
        return NurseryOrder(
            id = o.optString("id", ""),
            orderNumber = o.optString("orderNumber", "KSN-0001"),
            nurseryId = o.optString("nurseryId", ""),
            nurseryName = o.optString("nurseryName", ""),
            sellerUserId = o.optString("sellerUserId", ""),
            customerId = o.optString("customerId", ""),
            customerName = o.optString("customerName", ""),
            customerPhone = o.optString("customerPhone", ""),
            deliveryAddress = o.optString("deliveryAddress", ""),
            fulfillmentMode = o.optString("fulfillmentMode", "HOME_DELIVERY"),
            items = itemsList,
            subtotalAmount = subtotal,
            deliveryCharge = fee,
            totalAmount = o.optDouble("totalAmount", subtotal + fee),
            status = o.optString("status", "ORDER_PLACED"),
            paymentMethod = o.optString("paymentMethod", "CASH_ON_DELIVERY"),
            paymentStatus = o.optString("paymentStatus", "COD_PENDING"),
            deliveryPartnerId = o.optString("deliveryPartnerId", ""),
            deliveryPartnerName = o.optString("deliveryPartnerName", ""),
            deliveryPartnerPhone = o.optString("deliveryPartnerPhone", ""),
            deliveryAssignmentStatus = o.optString("deliveryAssignmentStatus", "UNASSIGNED"),
            deliveryOtpHash = o.optString("deliveryOtpHash", ""),
            verifiedOtpHash = o.optString("verifiedOtpHash", ""),
            cancellationReason = o.optString("cancellationReason", ""),
            failureReason = o.optString("failureReason", ""),
            disputeReason = o.optString("disputeReason", ""),
            customerLatitude = if (o.has("customerLatitude")) o.optDouble("customerLatitude") else null,
            customerLongitude = if (o.has("customerLongitude")) o.optDouble("customerLongitude") else null,
            nurseryLatitude = if (o.has("nurseryLatitude")) o.optDouble("nurseryLatitude") else null,
            nurseryLongitude = if (o.has("nurseryLongitude")) o.optDouble("nurseryLongitude") else null,
            orderDateMillis = o.optLong("orderDateMillis", System.currentTimeMillis()),
            updatedDateMillis = o.optLong("updatedDateMillis", System.currentTimeMillis()),
            pickedUpAtMillis = o.optLong("pickedUpAtMillis", 0L),
            outForDeliveryAtMillis = o.optLong("outForDeliveryAtMillis", 0L),
            deliveredAtMillis = o.optLong("deliveredAtMillis", 0L),
            notes = o.optString("notes", "")
        )
    }

    fun createStarterCatalogProducts(): List<NurseryProduct> {
        val now = System.currentTimeMillis()
        return listOf(
            NurseryProduct(
                id = "np_01",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "আম্রপালি আম কলম চারা (Grafted Amrapali)",
                category = NurseryProductCategory.FRUIT_PLANTS.code,
                variety = "Amrapali",
                plantAge = "১ বছর কলম",
                images = listOf("mango", "amrapali_grafted"),
                description = "উচ্চফলনশীল মিষ্টি আম্রপালি জাতের ১ বছর বয়সী সুস্থ কলম। ১ম বছর থেকেই মুকুল ও ফলন আসে।",
                regularPrice = 180.0,
                discountPrice = 140.0,
                availableStock = 45,
                reservedStock = 0,
                plantSize = "২-৩ ফুট (স্বাভাবিক বৃদ্ধি)",
                plantType = "কলম চারা (Grafted)",
                plantCareInstructions = "পর্যাপ্ত রোদে রাখুন। প্রথম ১৫ দিন নিয়মিত সকালে হালকা পানি দিন।",
                deliveryCharge = 40.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 50,
                serviceAreasCsv = "শিলিগুড়ি, মাটিগাড়া, জলপাইগুড়ি",
                productLocation = "শিলিগুড়ি, দার্জিলিং",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 7
            ),
            NurseryProduct(
                id = "np_02",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "টিভি-২৯ অনুমোদিত চা চারা (TV-29 Tea Clone)",
                category = NurseryProductCategory.OUTDOOR_PLANTS.code,
                variety = "TV-29 TRA Clone",
                plantAge = "৯ মাস ক্লোন",
                images = listOf("tea_clone", "tea_leaves"),
                description = "টি রিসার্চ অ্যাসোসিয়েশন (TRA) অনুমোদিত খরা-সহনশীল উচ্চফলনশীল টিভি-২৯ চা ক্লোন চারা।",
                regularPrice = 28.0,
                discountPrice = 20.0,
                availableStock = 500,
                reservedStock = 0,
                plantSize = "১-১.৫ ফুট (প্রোট্রে প্যাক)",
                plantType = "ভেরিফায়েড ক্লোন (TRA Approved)",
                plantCareInstructions = "চা বাগানের ছায়া গাছের নিচে রোপণ করুন।",
                deliveryCharge = 60.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 100,
                serviceAreasCsv = "শিলিগুড়ি, ডুয়ার্স, জলপাইগুড়ি",
                productLocation = "জলপাইগুড়ি / ডুয়ার্স",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 5
            ),
            NurseryProduct(
                id = "np_03",
                nurseryId = "app_kisan_phul",
                nurseryName = "মা তারা হাইটেক প্ল্যান্ট নার্সারি",
                sellerUserId = "usr_kisan_phul_2",
                productName = "ড্রাগন ফ্রুট চারা (রেড ভেলভেট ভ্যারাইটি)",
                category = NurseryProductCategory.FRUIT_PLANTS.code,
                variety = "Red Velvet Pitaya",
                plantAge = "৮ মাস কাটিং",
                images = listOf("dragon_fruit", "pitaya_plant"),
                description = "ভিয়েতনামি লাল মাংসল মিষ্টি ড্রাগন ফ্রুট চারা।",
                regularPrice = 120.0,
                discountPrice = 95.0,
                availableStock = 60,
                reservedStock = 0,
                plantSize = "১.৫ ফুট কাটিং চারা",
                plantType = "মাদার প্ল্যান্ট কাটিং",
                plantCareInstructions = "বেলে-দোআঁশ মাটিতে রোপণ করুন।",
                deliveryCharge = 45.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 40,
                serviceAreasCsv = "ময়নাগুড়ি, জলপাইগুড়ি",
                productLocation = "ময়নাগুড়ি, জলপাইগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 4
            ),
            NurseryProduct(
                id = "np_04",
                nurseryId = "app_kisan_phul",
                nurseryName = "মা তারা হাইটেক প্ল্যান্ট নার্সারি",
                sellerUserId = "usr_kisan_phul_2",
                productName = "হাইব্রিড জবা ও থাই গোলাপের চারা",
                category = NurseryProductCategory.FLOWER_PLANTS.code,
                variety = "Thai Rose & Hibiscus",
                plantAge = "৬ মাস",
                images = listOf("rose_flower", "hibiscus_hybrid"),
                description = "বারোমাসি রঙিন ফুলের গুচ্ছ। ব্যালকনি ও বাগানের সৌন্দর্যের জন্য আদর্শ।",
                regularPrice = 150.0,
                discountPrice = null,
                availableStock = 30,
                reservedStock = 0,
                plantSize = "টব সহ মাঝারি",
                plantType = "লেয়ারিং / কলম",
                plantCareInstructions = "প্রতিদিন ৪-৫ ঘণ্টা সরাসরি রোদ ও মাসে একবার জৈব সার দিন।",
                deliveryCharge = 35.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 25,
                serviceAreasCsv = "ময়নাগুড়ি, শিলিগুড়ি",
                productLocation = "ময়নাগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 3
            ),
            NurseryProduct(
                id = "np_05",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "স্নেক প্ল্যান্ট ও এরিকা পাম (ইনডোর)",
                category = NurseryProductCategory.INDOOR_PLANTS.code,
                variety = "Sansevieria & Areca",
                plantAge = "১ বছর",
                images = listOf("snake_plant", "areca_palm"),
                description = "ঘরের ভেতরের বাতাস পরিশোধক কম যত্নের ইনডোর গাছ।",
                regularPrice = 320.0,
                discountPrice = 270.0,
                availableStock = 25,
                reservedStock = 0,
                plantSize = "২ ফুট (টব সহ)",
                plantType = "ইনডোর অর্নামেন্টাল",
                plantCareInstructions = "উজ্জ্বল ছায়ায় রাখুন।",
                deliveryCharge = 50.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 50,
                serviceAreasCsv = "শিলিগুড়ি, দার্জিলিং",
                productLocation = "শিলিগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 2
            ),
            NurseryProduct(
                id = "np_06",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "প্রোট্রে টমেটো ও বেগুন হাইব্রিড চারা (৫০ পিস)",
                category = NurseryProductCategory.VEGETABLE_PLANTS.code,
                variety = "F1 Hybrid Protray",
                plantAge = "২৫ দিন",
                images = listOf("tomato_seedlings", "brinjal_tray"),
                description = "কোকোপিট ও ভার্মিকম্পোস্টে তৈরি জীবাণুমুক্ত ৫০ পিস সবজি চারা ট্রে।",
                regularPrice = 160.0,
                discountPrice = 125.0,
                availableStock = 80,
                reservedStock = 0,
                plantSize = "২৫ দিন বয়সী রেডি চারা",
                plantType = "প্রোট্রে হাইব্রিড চারা",
                plantCareInstructions = "বিকেলে রোপণ করুন ও গোড়ায় পরিমিত সেচ দিন।",
                deliveryCharge = 35.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 60,
                serviceAreasCsv = "শিলিগুড়ি, জলপাইগুড়ি, নকশালবাড়ি",
                productLocation = "দার্জিলিং",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 1
            ),
            NurseryProduct(
                id = "np_07",
                nurseryId = "app_kisan_phul",
                nurseryName = "মা তারা হাইটেক প্ল্যান্ট নার্সারি",
                sellerUserId = "usr_kisan_phul_2",
                productName = "কালমেঘ ও অশ্বগন্ধা ভেষজ চারা",
                category = NurseryProductCategory.MEDICINAL_PLANTS.code,
                variety = "Andrographis & Ashwagandha",
                plantAge = "৪ মাস",
                images = listOf("kalmegh", "ashwagandha"),
                description = "আয়ুর্বেদিক ও রোগ-প্রতিরোধক গুণসম্পন্ন প্রাকৃতিক ভেষজ চারা।",
                regularPrice = 90.0,
                discountPrice = 70.0,
                availableStock = 75,
                reservedStock = 0,
                plantSize = "১ ফুট",
                plantType = "দেশি ভেষজ চারা",
                plantCareInstructions = "যেকোনো মাটিতে সহজেই জন্মায়। অতিরিক্ত জলের প্রয়োজন হয় না।",
                deliveryCharge = 35.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 40,
                serviceAreasCsv = "জলপাইগুড়ি, শিলিগুড়ি",
                productLocation = "জলপাইগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 1
            ),
            NurseryProduct(
                id = "np_08",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "ভার্মিকম্পোস্ট ও ট্রাইকোডার্মা জৈব সার (৫ কেজি প্যাক)",
                category = NurseryProductCategory.FERTILIZERS.code,
                variety = "Vermicompost + Trichoderma",
                plantAge = "Fresh Batch",
                images = listOf("vermicompost"),
                description = "গাছের দ্রুত বৃদ্ধি ও মাটির উর্বরতা বাড়াতে ১০০% খাঁটি কেঁচো সার।",
                regularPrice = 160.0,
                discountPrice = 130.0,
                availableStock = 120,
                reservedStock = 0,
                plantSize = "৫ কেজি সিল্ড প্যাক",
                plantType = "জৈব সার",
                plantCareInstructions = "মাসে একবার প্রতিটি গাছের গোড়ায় ১০০-১৫০ গ্রাম মাটির সাথে মিশিয়ে দিন।",
                deliveryCharge = 45.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 50,
                serviceAreasCsv = "শিলিগুড়ি, দার্জিলিং, জলপাইগুড়ি",
                productLocation = "শিলিগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 1
            ),
            NurseryProduct(
                id = "np_09",
                nurseryId = "app_kisan_phul",
                nurseryName = "মা তারা হাইটেক প্ল্যান্ট নার্সারি",
                sellerUserId = "usr_kisan_phul_2",
                productName = "প্রুনিং কাঁচি ও স্প্রেয়ার সেট (বাগান সরঞ্জাম)",
                category = NurseryProductCategory.GARDENING_TOOLS.code,
                variety = "Stainless Steel Secateur",
                plantAge = "Brand New",
                images = listOf("pruning_shears"),
                description = "গাছের ডালপালা ছাঁটাই ও স্প্রে করার জন্য মজবুত স্টেইনলেস স্টিল টুল সেট।",
                regularPrice = 420.0,
                discountPrice = 350.0,
                availableStock = 35,
                reservedStock = 0,
                plantSize = "স্ট্যান্ডার্ড সাইজ",
                plantType = "বাগান সরঞ্জাম",
                plantCareInstructions = "ব্যবহারের পর শুকনো কাপড়ে মুছে নিরাপদে রাখুন।",
                deliveryCharge = 40.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 50,
                serviceAreasCsv = "জলপাইগুড়ি, শিলিগুড়ি",
                productLocation = "জলপাইগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 1
            ),
            NurseryProduct(
                id = "np_10",
                nurseryId = "app_siliguri_green",
                nurseryName = "উত্তরবঙ্গ গ্রিন নার্সারি ও টি রিসার্চ হাব",
                sellerUserId = "usr_pioneer_nursery_1",
                productName = "১০ ইঞ্চি টেরাকোটা ও ইউভি প্লাস্টিক টব সেট",
                category = NurseryProductCategory.POTS_ACCESSORIES.code,
                variety = "UV Planter Pot",
                plantAge = "New",
                images = listOf("planter_pot"),
                description = "ছাদবাগান ও বারান্দায় গাছ লাগানোর জন্য ড্রেনেজ হোলযুক্ত টেকসই টব।",
                regularPrice = 240.0,
                discountPrice = 199.0,
                availableStock = 65,
                reservedStock = 0,
                plantSize = "১০ ইঞ্চি ড্রেনেজ প্যাক",
                plantType = "টব ও আনুষঙ্গিক",
                plantCareInstructions = "পরিষ্কার করা সহজ এবং রোদে টেকসই।",
                deliveryCharge = 50.0,
                deliveryAvailable = true,
                deliveryRadiusKm = 50,
                serviceAreasCsv = "শিলিগুড়ি, দার্জিলিং",
                productLocation = "শিলিগুড়ি",
                isApproved = true,
                status = "ACTIVE",
                createdAtMillis = now - 86400000L * 1
            )
        )
    }
}
