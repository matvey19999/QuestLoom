package dev.veilforge.veilquests;

final class EditorMessages {
    private EditorMessages() {}
    static String display(String message,boolean russian){
        if(message==null)return russian?"Некорректное поле":"Invalid field";
        if(!russian)return message;
        switch(message){
            case "Invalid quest ID": return "Некорректный ID квеста";
            case "Invalid branch ID": return "Некорректный ID ветки";
            case "Enter an English quest name (1–64 characters)": return "Введите название квеста (EN), 1–64 символа";
            case "Enter a Russian quest name (1–64 characters)": return "Введите название квеста (RU), 1–64 символа";
            case "Description must be at most 240 characters": return "Описание должно содержать не более 240 символов и обычный текст";
            case "Select at most 12 prerequisite quests": return "Выберите не более 12 зависимостей";
            case "Quest coordinates must be within -32768 and 32768": return "Координаты квеста должны быть от -32768 до 32768";
            case "Enter valid X and Y coordinates": return "Введите целые числа в поля X и Y";
            case "Invalid quest icon": return "Выберите корректную иконку квеста";
            case "Invalid objective": return "Проверьте предмет, тип и количество в условиях";
            case "Invalid objective or reward count": return "Требуется 1–16 условий и не более 12 наград";
            case "Missing objectives": return "Добавьте хотя бы одно условие";
            case "Invalid reward": return "Проверьте предмет и количество награды";
            case "Invalid dependency id": return "Некорректная зависимость, выберите квест заново";
            case "Circular quest dependency": return "Эта связь создаёт циклическую зависимость квестов";
            case "Catalogue changed; refresh and try again": return "Каталог изменился. Проверьте данные и повторите сохранение";
            case "Editor permission required": return "Требуются права администратора";
            case "Quest already exists": return "Квест с таким ID уже существует";
            case "Quest not found": return "Квест не найден";
            case "Branch already exists": return "Ветка с таким ID уже существует";
            case "Branch not found": return "Ветка не найдена";
            case "Invalid branch": return "Проверьте название, группу и иконку ветки";
            case "No free quest position": return "Нет свободного места для задания";
            case "Save failed": return "Сервер не смог сохранить изменения";
            default:
                if(message.startsWith("Unknown or duplicate dependency:"))return "Зависимость отсутствует или повторяется: "+message.substring(message.indexOf(':')+1).trim();
                if(message.startsWith("Unknown branch or duplicate quest:"))return "Ветка не найдена или квест уже существует";
                return message;
        }
    }
}
