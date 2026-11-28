package com.vietnamultra.hub

/** Một trang trong Owner Hub. [hash] rỗng = trang Tổng quan. */
data class Section(val title: String, val hash: String, val icon: Int)

data class SectionGroup(val title: String, val items: List<Section>)

/** Liên kết phụ (mở ngoài hoặc tải file). [path] bắt đầu bằng "/" = đường dẫn trên synstack.gg. */
data class QuickLink(val title: String, val path: String, val icon: Int, val download: Boolean = false)

object Sections {

    val groups: List<SectionGroup> = listOf(
        SectionGroup(
            "Máy chủ", listOf(
                Section("Tổng quan", "", R.drawable.ic_home),
                Section("Game.ini", "#g=tools&f=rcon_gameini", R.drawable.ic_tune),
                Section("Lịch restart", "#g=tools&f=restart_ladder", R.drawable.ic_refresh),
                Section("RCON / Console", "#g=tools&f=server_console", R.drawable.ic_code),
                Section("Server liên kết", "#g=tools&f=tools_linked", R.drawable.ic_server),
            )
        ),
        SectionGroup(
            "Server", listOf(
                Section("Map editor", "#g=tools&f=map_editor", R.drawable.ic_place),
                Section("Body drops", "#g=tools&f=body_drops", R.drawable.ic_download),
                Section("Xoá xác (Corpse wipe)", "#g=tools&f=corpse_wipe", R.drawable.ic_delete),
                Section("Tin nhắn chào", "#g=tools&f=chat_welcome", R.drawable.ic_chat),
                Section("Kiểm soát dân số", "#g=tools&f=population", R.drawable.ic_people),
                Section("Grouping (nhóm)", "#g=tools&f=grouping", R.drawable.ic_people),
            )
        ),
        SectionGroup(
            "Người chơi", listOf(
                Section("Danh sách người chơi", "#g=tools&f=admin_players", R.drawable.ic_people),
                Section("Ví tiền (Wallets)", "#g=tools&f=admin_wallets", R.drawable.ic_paid),
                Section("Kho đồ (Storage)", "#g=tools&f=admin_storage", R.drawable.ic_gift),
                Section("Theo dõi người chơi", "#g=tools&f=admin_tracking", R.drawable.ic_search),
                Section("Theo dõi server", "#g=tools&f=server_tracking", R.drawable.ic_server),
                Section("Anti-cheat", "#g=tools&f=anticheat", R.drawable.ic_shield),
            )
        ),
        SectionGroup(
            "Quản trị", listOf(
                Section("Admin & phân quyền", "#g=team_access_hub&f=team_access", R.drawable.ic_shield),
                Section("Màu tên staff", "#g=tools&f=admin_names_normal", R.drawable.ic_tune),
                Section("Admin server", "#g=admin_server", R.drawable.ic_server),
            )
        ),
        SectionGroup(
            "Nền tảng", listOf(
                Section("Website", "#o=website_design", R.drawable.ic_globe),
                Section("Overlay trong game", "#g=overlay&f=overlay_app", R.drawable.ic_launch),
                Section("Bot Discord", "#o=invite_bot", R.drawable.ic_chat),
                Section("Launcher", "#g=launcher&f=launcher_page", R.drawable.ic_launch),
            )
        ),
        SectionGroup(
            "Tính năng", listOf(
                Section("Player tools / Garage", "#g=playertools&f=garage", R.drawable.ic_star),
                Section("Voice transcripts", "#g=tools&f=admin_voice&p=transcripts", R.drawable.ic_chat),
                Section("Kinh tế (Economy)", "#g=economy&f=currency_settings", R.drawable.ic_paid),
                Section("Phần thưởng (Rewards)", "#g=rewards&p=daily", R.drawable.ic_gift),
                Section("Gameplay", "#g=gameplay&f=pve_server", R.drawable.ic_star),
                Section("Fun actions", "#g=fun&p=size_mod", R.drawable.ic_bolt),
                Section("PT grab", "#g=tools&f=pteracarry", R.drawable.ic_bolt),
                Section("Species grab", "#g=tools&f=species_grab", R.drawable.ic_bolt),
                Section("Zombie mode", "#g=tools&f=zombie", R.drawable.ic_bolt),
                Section("AI transformation", "#g=tools&f=custom_ai", R.drawable.ic_bolt),
                Section("Gore", "#g=tools&f=tools_gore", R.drawable.ic_bolt),
                Section("Vùng (Zones)", "#g=zones&f=zones", R.drawable.ic_place),
                Section("Thời tiết", "#g=tools&f=weather", R.drawable.ic_cloud),
                Section("Điều khiển AI", "#g=zones&f=zones&p=ai", R.drawable.ic_code),
                Section("AI theo vị trí", "#g=tools&f=dynamic_ai", R.drawable.ic_place),
                Section("Clan", "#g=clans", R.drawable.ic_people),
                Section("Membership", "#g=memberships", R.drawable.ic_card),
                Section("Sự kiện (Events)", "#g=events&p=event", R.drawable.ic_event),
                Section("Deathmatch", "#g=deathmatch", R.drawable.ic_bolt),
            )
        ),
        SectionGroup(
            "Khác", listOf(
                Section("API", "#g=tools&f=admin_api", R.drawable.ic_code),
                Section("Thanh toán (Billing)", "#o=billing", R.drawable.ic_card),
                Section("Có gì mới", "#o=whats_new", R.drawable.ic_bell),
            )
        ),
    )

    fun quickLinks(serverId: String): List<QuickLink> = listOf(
        QuickLink("Thông báo", "/portal/notifications", R.drawable.ic_bell),
        QuickLink("Client area", "/portal", R.drawable.ic_card),
        QuickLink("Mở website vietnamultra.com", "https://vietnamultra.com/", R.drawable.ic_globe),
        QuickLink("Trang admin website", "https://vietnamultra.com/admin", R.drawable.ic_open),
        QuickLink("Trang launcher", "https://vietnamultra.com/launcher", R.drawable.ic_launch),
        QuickLink("Tải HostKit (Windows)", "/hostkit/windows/latest.zip", R.drawable.ic_download, true),
        QuickLink("Tải HostKit (Linux)", "/hostkit/linux/latest.zip", R.drawable.ic_download, true),
        QuickLink("Tải server ~mods paks", "/api/ownerhub/server/$serverId/mods-paks.zip", R.drawable.ic_download, true),
    )

    val all: List<Section> get() = groups.flatMap { it.items }
}
