package com.example.server.domain.reward.service.command;

import com.example.server.domain.reward.entity.vo.HistoryMessage;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import static com.example.server.domain.reward.service.command.PointExperienceProvisionInformation.*;

@Getter
@RequiredArgsConstructor
public enum RewardType {
    ATTENDANCE_TODAY(ATTENDANCE_ONE_DAY_POINT, ATTENDANCE_ONE_DAY_EXP, HistoryMessage.ATTENDANCE_COMPLETED_TODAY),
    ATTENDANCE_WEEK(ATTENDANCE_ALL_WEEK_POINT, ATTENDANCE_ALL_WEEK_EXP, HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK),
    READ_CONTENT(0, COMPLETE_READ_CONTENT_EXP, HistoryMessage.READ_THE_CONTENT),
    QUIZ_CORRECT(CORRECT_ANSWER_POINT, CORRECT_ANSWER_EXPERIENCE, HistoryMessage.QUIZ_ANSWERS),
    QUIZ_WRONG(WRONG_ANSWER_POINT, WRONG_ANSWER_EXPERIENCE, HistoryMessage.QUIZ_CHALLENGE),
    MISSION(MISSION_POINT, MISSION_EXP, HistoryMessage.MISSION_ACCOMPLISHED_TODAY),
    MISSION_ALL(MISSION_ALL_POINT, MISSION_ALL_EXP, HistoryMessage.MISSION_ALL_ACCOMPLISHED_TODAY),
    WATCH_AD(WATCH_AD_REWARDS_POINT, 0, HistoryMessage.WATCH_ADS_COMPLETED);

    private final int point;
    private final int exp;
    private final HistoryMessage reason;
}