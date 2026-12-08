-- =========================================================
-- V2: 보상 기준 및 캐릭터 레벨 기준 변경
-- =========================================================

-- 1. 레벨 기준 변경 (레벨 기준 화면 표시용, CharacterLevel enum과 맞춤)
UPDATE character_data SET exp = 0    WHERE level = 1;
UPDATE character_data SET exp = 100  WHERE level = 2;
UPDATE character_data SET exp = 300  WHERE level = 3;
UPDATE character_data SET exp = 700  WHERE level = 4;
UPDATE character_data SET exp = 1300 WHERE level = 5;

-- 2. 중복된 보상 설명 정리
--    같은 reward_type 중 id가 가장 작은 행 하나만 남김
DELETE r1
FROM reward_info_data r1
JOIN reward_info_data r2
  ON r1.reward_type = r2.reward_type
 AND r1.id > r2.id;

-- 3. 글 열람 비용 문구 변경 (30 → 25포인트)
UPDATE reward_info_data
SET reward_description = '포인트를 사용해 더 많은 글을 읽을 수 있어요 글 한 편당 25포인트가 필요해요'
WHERE reward_type = '포인트';

-- 4. 보상 내역 사유에 '전체 미션 달성' 추가
--    기존 값 순서는 그대로 두고 맨 뒤에 추가 (중간에 넣으면 테이블 전체를 다시 써서 느려짐)
ALTER TABLE reward_history
    MODIFY COLUMN reason ENUM(
        'ATTENDANCE_COMPLETED_THIS_WEEK',
        'ATTENDANCE_COMPLETED_TODAY',
        'MISSION_ACCOMPLISHED_TODAY',
        'QUIZ_ANSWERS',
        'QUIZ_CHALLENGE',
        'READ_THE_CONTENT',
        'WATCH_ADS_COMPLETED',
        'MISSION_ALL_ACCOMPLISHED_TODAY'
    ) NOT NULL;