#!/usr/bin/env bash
# Перевірка 9 CRUD-операцій тестів. Запускати на чистій базі (після Liquibase є заняття 1 і 2).
# Інший порт: BASE=localhost:8081 ./check-crud.sh
URL=${BASE:-localhost:8080}/lessons
J=(-H "Content-Type: application/json")
U=(-H "X-User-Id: 7")

check() {
  local name=$1 expected=$2; shift 2
  local code
  code=$(curl -s -o /tmp/body.json -w '%{http_code}' "$@")
  if [ "$code" = "$expected" ]; then echo "✅ $name: $code"; else
    echo "❌ $name: очікували $expected, отримали $code"; cat /tmp/body.json; echo; fi
}
id() { grep -o '"id":[0-9]*' /tmp/body.json | sed -n "${1}p" | cut -d: -f2; }

# --- 1. POST тесту
check "1 POST тест без name/maxMark"   201 -X POST "${J[@]}" "${U[@]}" $URL/1/tests -d '{"questions":[
  {"type":"SINGLE","textQuestion":"Який порт SSH?","answers":[{"textAnswer":"22","isCorrect":true},{"textAnswer":"80","isCorrect":false}]},
  {"type":"TEXT","textQuestion":"Команда для таблиці маршрутів?","answers":[{"textAnswer":"ip route","isCorrect":true}]}]}'
grep -q '"name":"Основи маршрутизації"' /tmp/body.json && grep -q '"maxMark":5' /tmp/body.json \
  && echo "✅ name і maxMark взялися із заняття" || echo "❌ name/maxMark не із заняття"
T=$(id 1); Q=$(id 2); A1=$(id 3); A2=$(id 4); QT=$(id 5)
check "1 POST SINGLE з 2 правильними"  400 -X POST "${J[@]}" "${U[@]}" $URL/1/tests -d '{"questions":[
  {"type":"SINGLE","textQuestion":"x","answers":[{"textAnswer":"a","isCorrect":true},{"textAnswer":"b","isCorrect":true}]}]}'
check "1 POST без X-User-Id"           400 -X POST "${J[@]}" $URL/1/tests -d '{"questions":[]}'
check "1 POST неіснуюче заняття"       404 -X POST "${J[@]}" "${U[@]}" $URL/99/tests -d '{"questions":[
  {"type":"TEXT","textQuestion":"x","answers":[{"textAnswer":"a","isCorrect":true}]}]}'

# --- 2. PATCH тесту
check "2 PATCH тесту"                  200 -X PATCH "${J[@]}" $URL/1/tests/$T -d '{"name":"Нова назва","maxMark":10}'
grep -q '"dateChanged":"' /tmp/body.json && echo "✅ dateChanged оновлено" || echo "❌ dateChanged порожній"
check "2 PATCH тест чужого заняття"    404 -X PATCH "${J[@]}" $URL/2/tests/$T -d '{"name":"x"}'
check "2 PATCH maxMark 0"              400 -X PATCH "${J[@]}" $URL/1/tests/$T -d '{"maxMark":0}'

# --- 6. POST питання
check "6 POST питання MULTIPLE"        201 -X POST "${J[@]}" $URL/1/tests/$T/questions -d '{"type":"MULTIPLE","textQuestion":"TCP-протоколи?",
  "answers":[{"textAnswer":"HTTP","isCorrect":true},{"textAnswer":"SSH","isCorrect":true},{"textAnswer":"DNS","isCorrect":false}]}'
QM=$(id 1)
check "6 POST MULTIPLE без правильних" 400 -X POST "${J[@]}" $URL/1/tests/$T/questions -d '{"type":"MULTIPLE","textQuestion":"x",
  "answers":[{"textAnswer":"a"},{"textAnswer":"b"}]}'

# --- 5. PATCH питання
check "5 PATCH текст питання"          200 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q -d '{"textQuestion":"Порт SSH за замовчуванням?"}'
check "5 PATCH MULTIPLE→SINGLE (2 прав.)" 400 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$QM -d '{"type":"SINGLE"}'
check "5 PATCH SINGLE→MULTIPLE"        200 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q -d '{"type":"MULTIPLE"}'
check "5 PATCH назад у SINGLE"         200 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q -d '{"type":"SINGLE"}'

# --- 8. POST відповіді
check "8 POST друга правильна в SINGLE" 400 -X POST "${J[@]}" $URL/1/tests/$T/questions/$Q/answers -d '{"textAnswer":"2222","isCorrect":true}'
check "8 POST неправильна в SINGLE"    201 -X POST "${J[@]}" $URL/1/tests/$T/questions/$Q/answers -d '{"textAnswer":"443","isCorrect":false}'
A3=$(id 1)

# --- 9. PATCH відповіді
check "9 PATCH текст відповіді"        200 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q/answers/$A1 -d '{"textAnswer":"22 (TCP)"}'
check "9 PATCH зняти єдину правильну"  400 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q/answers/$A1 -d '{"isCorrect":false}'
check "9 PATCH інша стає правильною"   200 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$Q/answers/$A3 -d '{"isCorrect":true}'
check "9 PATCH відповідь чужого питання" 404 -X PATCH "${J[@]}" $URL/1/tests/$T/questions/$QM/answers/$A1 -d '{"textAnswer":"x"}'

# --- 7. DELETE відповіді
check "7 DELETE єдину правильну"       400 -X DELETE $URL/1/tests/$T/questions/$Q/answers/$A3
check "7 DELETE неправильну"           204 -X DELETE $URL/1/tests/$T/questions/$Q/answers/$A2
check "7 DELETE до <2 відповідей"      400 -X DELETE $URL/1/tests/$T/questions/$Q/answers/$A1

# --- 4. DELETE питання
check "4 DELETE питання TEXT"          204 -X DELETE $URL/1/tests/$T/questions/$QT
check "4 DELETE те саме ще раз"        404 -X DELETE $URL/1/tests/$T/questions/$QT

# --- GET (для перевірки)
check "GET тесту"                      200 $URL/1/tests/$T
echo "   питань у тесті: $(grep -o '"textQuestion"' /tmp/body.json | wc -l) (очікуємо 2)"

# --- 3. DELETE тесту
check "3 DELETE тест чужого заняття"   404 -X DELETE $URL/2/tests/$T
check "3 DELETE тесту"                 204 -X DELETE $URL/1/tests/$T
check "3 GET видаленого тесту"         404 $URL/1/tests/$T
