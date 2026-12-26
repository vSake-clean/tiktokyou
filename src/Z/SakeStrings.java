package Z;

import java.util.Map;

/**
 * SakeTok: texts of the screens this fork adds, and its own names for a few inherited ones. Added on top of
 * the tables in Z.is and Z.PolishStrings; a language without a table here gets the English texts.
 */
public abstract class SakeStrings {
    public static void apply(String language, Map map) {
        if (map == null) {
            return;
        }
        if ("pl".equals(language)) {
            polish(map);
        } else if ("ru".equals(language)) {
            russian(map);
        } else {
            english(map);
        }
    }

    private static void english(Map map) {
        map.put("launcher_icon_default", "SakeTok");
        map.put("launcher_icon_cheese", "TikTok");
        map.put("launcher_icon_graffiti", "Old logo");
        map.put("launcher_icon_nostalgic", "Black & white");
        map.put("launcher_icon_parody", "White");
        map.put("filter_likes", "Min likes");
        map.put("filter_views", "Min views");
        map.put("filter_max_likes", "Max likes");
        map.put("filter_max_views", "Max views");
        map.put("section_header_logo", "Header logo");
        map.put("header_logo_circle", "Old note in a circle");
        map.put("section_emoji", "Emoji");
        map.put("emoji_style_system", "Phone emoji");
        map.put("emoji_style_tiktok", "TikTok emoji");
        map.put("emoji_style_restart", "Restart the app to apply");
        map.put("emoji_style_noto", "Noto Color Emoji");
        map.put("emoji_noto_title", "Download Noto Color Emoji?");
        map.put("emoji_noto_desc", "Google's emoji font (%1$s) will be downloaded from %2$s. Emoji in the app will use it after a restart.");
        map.put("emoji_noto_download", "Download");
        map.put("emoji_noto_failed", "Download failed");
        map.put("emoji_noto_ready", "Noto Color Emoji downloaded. Restart the app to apply");
        map.put("emoji_noto_remove_title", "Remove Noto Color Emoji?");
        map.put("emoji_noto_remove_desc", "The downloaded font (%s) will be deleted and the app goes back to the phone's emoji.");
        map.put("emoji_noto_remove", "Remove");
        map.put("section_sticker_packs", "Sticker packs");
        map.put("sticker_packs_mine", "My packs");
        map.put("sticker_packs_tiktok", "TikTok packs");
        map.put("sticker_pack_add", "Add to pack");
        map.put("sticker_pack_new", "New pack");
        map.put("sticker_pack_name", "Pack name");
        map.put("sticker_pack_count", "%d stickers");
        map.put("sticker_pack_added", "Added to «%s»");
        map.put("sticker_pack_done", "Done");
        map.put("sticker_pack_back", "Back");
        map.put("sticker_pack_empty", "No packs yet. Long-press a sticker in a comment or in the sticker panel and choose «Add to pack».");
        map.put("sticker_pack_edit_hint", "Tap a sticker to move or remove it. The first sticker is the pack icon.");
        map.put("sticker_pack_rename", "Rename");
        map.put("sticker_pack_up", "Move up");
        map.put("sticker_pack_down", "Move down");
        map.put("sticker_pack_delete", "Delete pack");
        map.put("sticker_pack_delete_title", "Delete pack?");
        map.put("sticker_pack_delete_desc", "«%s» disappears from the sticker panel. The stickers themselves stay on TikTok.");
        map.put("sticker_pack_first", "Make first (pack icon)");
        map.put("sticker_pack_left", "Move left");
        map.put("sticker_pack_right", "Move right");
        map.put("sticker_pack_remove", "Remove from pack");
        map.put("sticker_packs_hide_all", "Hide all TikTok packs");
        map.put("sticker_packs_tiktok_desc", "Checked packs don't show in the sticker panel.");
        map.put("sticker_packs_tiktok_empty", "Open the sticker panel in comments once and TikTok's packs show up here.");
        map.put("sticker_packs_all_hidden", "All hidden");
        map.put("sticker_packs_hidden_count", "%d hidden");
        map.put("sticker_pack_pick", "Add stickers");
        map.put("sticker_pack_favourites", "Favourites");
        map.put("sticker_pack_pick_desc", "Tap a sticker to add or remove it. Framed stickers are in the pack.");
        map.put("sticker_pack_pick_empty", "No stickers yet. Open the sticker panel in comments first (favourites and TikTok packs load there), then come back.");
        map.put("filter_input_to", "Up to");
        map.put("filter_max_likes_sheet_title", "Maximum likes");
        map.put("filter_max_likes_sheet_desc", "Hides videos from the feed that have more than the specified number of likes.");
        map.put("filter_max_views_sheet_title", "Maximum views");
        map.put("filter_max_views_sheet_desc", "Hides videos from the feed that have more than the specified number of views.");
        map.put("backup_save", "Save a backup");
        map.put("backup_restore", "Restore a backup");
        map.put("backup_saved", "Backup saved");
        map.put("backup_failed", "That did not work. Try another folder.");
        map.put("backup_bad_file", "This is not a SakeTok backup");
        map.put("backup_content", "From %1$s: %2$d packs with %3$d stickers, %4$d settings. Nothing you have now is deleted.");
        map.put("backup_all", "Restore everything");
        map.put("backup_only_packs", "Only the sticker packs");
        map.put("backup_restored", "Restored, new stickers: %d");
        map.put("header_logo_tile", "App icon");
        map.put("header_logo_mark", "Mark only");
        map.put("header_logo_neon", "Neon");
        map.put("header_logo_note", "Old note");
        map.put("launcher_icon_metal", "Neon");
    }

    private static void russian(Map map) {
        map.put("launcher_icon_default", "SakeTok");
        map.put("launcher_icon_cheese", "TikTok");
        map.put("launcher_icon_graffiti", "Старый логотип");
        map.put("launcher_icon_nostalgic", "Чёрно-белая");
        map.put("launcher_icon_parody", "Белая");
        map.put("filter_likes", "Мин. лайков");
        map.put("filter_views", "Мин. просмотров");
        map.put("filter_max_likes", "Макс. лайков");
        map.put("filter_max_views", "Макс. просмотров");
        map.put("section_header_logo", "Логотип в шапке");
        map.put("header_logo_circle", "Старая нота в круге");
        map.put("section_emoji", "Эмодзи");
        map.put("emoji_style_system", "Эмодзи телефона");
        map.put("emoji_style_tiktok", "Эмодзи TikTok");
        map.put("emoji_style_restart", "Перезапустите приложение, чтобы применить");
        map.put("emoji_style_noto", "Noto Color Emoji");
        map.put("emoji_noto_title", "Скачать Noto Color Emoji?");
        map.put("emoji_noto_desc", "Шрифт эмодзи Google (%1$s) будет загружен с %2$s. Эмодзи в приложении будут использовать его после перезапуска.");
        map.put("emoji_noto_download", "Скачать");
        map.put("emoji_noto_failed", "Не удалось скачать");
        map.put("emoji_noto_ready", "Noto Color Emoji загружен. Перезапустите приложение, чтобы применить");
        map.put("emoji_noto_remove_title", "Удалить Noto Color Emoji?");
        map.put("emoji_noto_remove_desc", "Загруженный шрифт (%s) будет удалён, приложение вернётся к эмодзи телефона.");
        map.put("emoji_noto_remove", "Удалить");
        map.put("section_sticker_packs", "Наборы стикеров");
        map.put("sticker_packs_mine", "Мои наборы");
        map.put("sticker_packs_tiktok", "Наборы TikTok");
        map.put("sticker_pack_add", "Добавить в набор");
        map.put("sticker_pack_new", "Новый набор");
        map.put("sticker_pack_name", "Название набора");
        map.put("sticker_pack_count", "Стикеров: %d");
        map.put("sticker_pack_added", "Добавлено в «%s»");
        map.put("sticker_pack_done", "Готово");
        map.put("sticker_pack_back", "Назад");
        map.put("sticker_pack_empty", "Наборов пока нет. Зажмите стикер в комментарии или в панели стикеров и выберите «Добавить в набор».");
        map.put("sticker_pack_edit_hint", "Нажмите на стикер, чтобы переместить или убрать его. Первый стикер — значок набора.");
        map.put("sticker_pack_rename", "Переименовать");
        map.put("sticker_pack_up", "Переместить выше");
        map.put("sticker_pack_down", "Переместить ниже");
        map.put("sticker_pack_delete", "Удалить набор");
        map.put("sticker_pack_delete_title", "Удалить набор?");
        map.put("sticker_pack_delete_desc", "Набор «%s» исчезнет из панели стикеров. Сами стикеры в TikTok останутся.");
        map.put("sticker_pack_first", "Сделать первым (значок набора)");
        map.put("sticker_pack_left", "Переместить влево");
        map.put("sticker_pack_right", "Переместить вправо");
        map.put("sticker_pack_remove", "Убрать из набора");
        map.put("sticker_packs_hide_all", "Скрыть все наборы TikTok");
        map.put("sticker_packs_tiktok_desc", "Отмеченные наборы не показываются в панели стикеров.");
        map.put("sticker_packs_tiktok_empty", "Откройте панель стикеров в комментариях, и здесь появятся наборы TikTok.");
        map.put("sticker_packs_all_hidden", "Все скрыты");
        map.put("sticker_packs_hidden_count", "Скрыто: %d");
        map.put("sticker_pack_pick", "Добавить стикеры");
        map.put("sticker_pack_favourites", "Избранное");
        map.put("sticker_pack_pick_desc", "Нажмите на стикер, чтобы добавить или убрать его. Рамкой отмечены стикеры из набора.");
        map.put("sticker_pack_pick_empty", "Стикеров пока нет. Откройте панель стикеров в комментариях (избранное и наборы TikTok загружаются там) и вернитесь сюда.");
        map.put("filter_input_to", "До");
        map.put("filter_max_likes_sheet_title", "Максимум лайков");
        map.put("filter_max_likes_sheet_desc", "Скрывает из ленты видео, набравшие больше указанного числа лайков.");
        map.put("filter_max_views_sheet_title", "Максимум просмотров");
        map.put("filter_max_views_sheet_desc", "Скрывает из ленты видео, набравшие больше указанного числа просмотров.");
        map.put("backup_save", "Сохранить копию");
        map.put("backup_restore", "Восстановить из копии");
        map.put("backup_saved", "Копия сохранена");
        map.put("backup_failed", "Не получилось. Попробуйте другую папку.");
        map.put("backup_bad_file", "Это не копия SakeTok");
        map.put("backup_content", "От %1$s: наборов %2$d, стикеров %3$d, настроек %4$d. Ничего из текущего не удалится.");
        map.put("backup_all", "Восстановить всё");
        map.put("backup_only_packs", "Только наборы стикеров");
        map.put("backup_restored", "Готово, новых стикеров: %d");
        map.put("header_logo_tile", "Значок приложения");
        map.put("header_logo_mark", "Только знак");
        map.put("header_logo_neon", "Неон");
        map.put("header_logo_note", "Старая нота");
        map.put("launcher_icon_metal", "Неон");
    }

    private static void polish(Map map) {
        map.put("filter_max_likes", "Maks. polubień");
        map.put("filter_max_views", "Maks. wyświetleń");
        map.put("filter_input_to", "Do");
        map.put("filter_max_likes_sheet_title", "Maksimum polubień");
        map.put("filter_max_likes_sheet_desc", "Ukrywa filmy, które mają więcej polubień niż podana liczba.");
        map.put("filter_max_views_sheet_title", "Maksimum wyświetleń");
        map.put("filter_max_views_sheet_desc", "Ukrywa filmy, które mają więcej wyświetleń niż podana liczba.");
        map.put("section_emoji", "Emoji");
        map.put("emoji_style_system", "Emoji telefonu");
        map.put("emoji_style_tiktok", "Emoji TikToka");
        map.put("emoji_style_restart", "Uruchom aplikację ponownie, aby zobaczyć zmianę");
        map.put("emoji_style_noto", "Noto Color Emoji");
        map.put("emoji_noto_title", "Pobrać Noto Color Emoji?");
        map.put("emoji_noto_desc", "Czcionka emoji Google (%1$s) zostanie pobrana z %2$s. Emoji w aplikacji zmienią się po ponownym uruchomieniu.");
        map.put("emoji_noto_download", "Pobierz");
        map.put("emoji_noto_failed", "Nie udało się pobrać");
        map.put("emoji_noto_ready", "Noto Color Emoji pobrane. Uruchom aplikację ponownie, aby zobaczyć zmianę");
        map.put("emoji_noto_remove_title", "Usunąć Noto Color Emoji?");
        map.put("emoji_noto_remove_desc", "Pobrana czcionka (%s) zostanie usunięta, a aplikacja wróci do emoji telefonu.");
        map.put("emoji_noto_remove", "Usuń");
        map.put("section_sticker_packs", "Paczki naklejek");
        map.put("sticker_packs_mine", "Moje paczki");
        map.put("sticker_packs_tiktok", "Paczki TikToka");
        map.put("sticker_pack_add", "Dodaj do paczki");
        map.put("sticker_pack_new", "Nowa paczka");
        map.put("sticker_pack_name", "Nazwa paczki");
        map.put("sticker_pack_count", "Naklejki: %d");
        map.put("sticker_pack_added", "Dodano do „%s”");
        map.put("sticker_pack_done", "Gotowe");
        map.put("sticker_pack_back", "Wstecz");
        map.put("sticker_pack_empty", "Nie masz jeszcze paczek. Dotknij „Nowa paczka”, a potem dodaj do niej naklejki.");
        map.put("sticker_pack_edit_hint", "Dotknij naklejki, aby ją przesunąć lub usunąć. Pierwsza naklejka jest ikoną paczki.");
        map.put("sticker_pack_rename", "Zmień nazwę");
        map.put("sticker_pack_up", "Przesuń wyżej");
        map.put("sticker_pack_down", "Przesuń niżej");
        map.put("sticker_pack_delete", "Usuń paczkę");
        map.put("sticker_pack_delete_title", "Usunąć paczkę?");
        map.put("sticker_pack_delete_desc", "Paczka „%s” zniknie z panelu naklejek. Same naklejki zostaną na TikToku.");
        map.put("sticker_pack_first", "Ustaw jako pierwszą (ikona paczki)");
        map.put("sticker_pack_left", "Przesuń w lewo");
        map.put("sticker_pack_right", "Przesuń w prawo");
        map.put("sticker_pack_remove", "Usuń z paczki");
        map.put("sticker_packs_hide_all", "Ukryj wszystkie paczki TikToka");
        map.put("sticker_packs_tiktok_desc", "Zaznaczone paczki nie pokazują się w panelu naklejek.");
        map.put("sticker_packs_tiktok_empty", "Otwórz raz panel naklejek w komentarzach, a paczki TikToka pojawią się tutaj.");
        map.put("sticker_packs_all_hidden", "Wszystkie ukryte");
        map.put("sticker_packs_hidden_count", "Ukryte: %d");
        map.put("sticker_pack_pick", "Dodaj naklejki");
        map.put("sticker_pack_favourites", "Ulubione");
        map.put("sticker_pack_pick_desc", "Dotknij naklejki, aby ją dodać lub usunąć. Naklejki w ramce są już w paczce.");
        map.put("sticker_pack_pick_empty", "Nie ma jeszcze naklejek. Otwórz najpierw panel naklejek w komentarzach (tam wczytują się ulubione i paczki TikToka) i wróć tutaj.");
        map.put("backup_save", "Zapisz kopię");
        map.put("backup_restore", "Przywróć z kopii");
        map.put("backup_saved", "Kopia zapisana");
        map.put("backup_failed", "Nie udało się. Wybierz inny folder.");
        map.put("backup_bad_file", "To nie jest kopia SakeTok");
        map.put("backup_content", "Z dnia %1$s: paczki: %2$d, naklejki: %3$d, ustawienia: %4$d. Nic z tego, co masz teraz, nie zniknie.");
        map.put("backup_all", "Przywróć wszystko");
        map.put("backup_only_packs", "Tylko paczki naklejek");
        map.put("backup_restored", "Gotowe, nowe naklejki: %d");
        map.put("section_header_logo", "Logo w nagłówku");
        map.put("header_logo_tile", "Ikona aplikacji");
        map.put("header_logo_mark", "Sam znak");
        map.put("header_logo_neon", "Neon");
        map.put("header_logo_note", "Stara nuta");
        map.put("header_logo_circle", "Stara nuta w kółku");
        map.put("launcher_icon_metal", "Neon");
        map.put("launcher_icon_graffiti", "Stare logo");
        map.put("launcher_icon_default", "SakeTok");
        map.put("launcher_icon_cheese", "TikTok");
        map.put("launcher_icon_nostalgic", "Czarno-biała");
        map.put("launcher_icon_parody", "Biała");
    }
}
