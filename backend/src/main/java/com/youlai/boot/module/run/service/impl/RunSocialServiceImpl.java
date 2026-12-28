package com.youlai.boot.module.run.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.youlai.boot.common.exception.BusinessException;
import com.youlai.boot.common.result.PageResult;
import com.youlai.boot.framework.security.util.SecurityUtils;
import com.youlai.boot.module.run.mapper.*;
import com.youlai.boot.module.run.model.entity.*;
import com.youlai.boot.module.run.model.form.SocialCommentForm;
import com.youlai.boot.module.run.model.form.SocialPostForm;
import com.youlai.boot.module.run.model.vo.*;
import com.youlai.boot.module.run.service.RunSocialService;
import com.youlai.boot.system.mapper.UserMapper;
import com.youlai.boot.system.model.entity.SysUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RunSocialServiceImpl implements RunSocialService {

    private final RunSocialPostMapper postMapper;
    private final RunSocialLikeMapper likeMapper;
    private final RunSocialCommentMapper commentMapper;
    private final RunUserFollowMapper followMapper;
    private final RunRecordMapper recordMapper;
    private final UserMapper userMapper;

    @Override
    public PageResult<SocialPostVO> feed(int pageNum, int pageSize, String scope) {
        Long me = SecurityUtils.getUserId();
        LambdaQueryWrapper<RunSocialPost> qw = new LambdaQueryWrapper<>();
        if ("mine".equals(scope)) {
            qw.eq(RunSocialPost::getUserId, me);
        } else if ("following".equals(scope)) {
            List<Long> ids = followingIds(me);
            ids.add(me);
            qw.in(RunSocialPost::getUserId, ids);
        }
        qw.orderByDesc(RunSocialPost::getCreateTime);
        Page<RunSocialPost> page = postMapper.selectPage(new Page<>(pageNum, pageSize), qw);

        Page<SocialPostVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<SocialPostVO> list = new ArrayList<>();
        for (RunSocialPost p : page.getRecords()) {
            list.add(toPostVO(p, me, true));
        }
        voPage.setRecords(list);
        return PageResult.success(voPage);
    }

    @Override
    public SocialPostVO createPost(SocialPostForm form) {
        Long me = SecurityUtils.getUserId();
        String content = form.getContent() == null ? "" : form.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException("动态内容不能为空");
        }
        if (content.length() > 500) {
            throw new BusinessException("动态内容不能超过 500 字");
        }
        if (form.getRecordId() != null) {
            RunRecord r = recordMapper.selectById(form.getRecordId());
            if (r == null || !me.equals(r.getUserId())) {
                throw new BusinessException("关联的跑步记录不存在");
            }
        }
        RunSocialPost p = new RunSocialPost();
        p.setUserId(me);
        p.setContent(content);
        p.setRecordId(form.getRecordId());
        p.setLikeCount(0);
        p.setCommentCount(0);
        postMapper.insert(p);
        return toPostVO(postMapper.selectById(p.getId()), me, true);
    }

    @Override
    public void deletePost(Long postId) {
        Long me = SecurityUtils.getUserId();
        RunSocialPost p = postMapper.selectById(postId);
        if (p == null) {
            throw new BusinessException("动态不存在");
        }
        if (!me.equals(p.getUserId())) {
            throw new BusinessException("只能删除自己的动态");
        }
        likeMapper.delete(new LambdaQueryWrapper<RunSocialLike>().eq(RunSocialLike::getPostId, postId));
        commentMapper.delete(new LambdaQueryWrapper<RunSocialComment>().eq(RunSocialComment::getPostId, postId));
        postMapper.deleteById(postId);
    }

    @Override
    public Map<String, Object> toggleLike(Long postId) {
        Long me = SecurityUtils.getUserId();
        RunSocialPost p = postMapper.selectById(postId);
        if (p == null) {
            throw new BusinessException("动态不存在");
        }
        RunSocialLike exist = likeMapper.selectOne(new LambdaQueryWrapper<RunSocialLike>()
                .eq(RunSocialLike::getPostId, postId).eq(RunSocialLike::getUserId, me).last("limit 1"));
        boolean liked;
        if (exist != null) {
            likeMapper.deleteById(exist.getId());
            liked = false;
        } else {
            RunSocialLike like = new RunSocialLike();
            like.setPostId(postId);
            like.setUserId(me);
            likeMapper.insert(like);
            liked = true;
        }
        long count = likeMapper.selectCount(new LambdaQueryWrapper<RunSocialLike>().eq(RunSocialLike::getPostId, postId));
        p.setLikeCount((int) count);
        postMapper.updateById(p);
        Map<String, Object> out = new HashMap<>();
        out.put("liked", liked);
        out.put("likeCount", count);
        return out;
    }

    @Override
    public List<SocialCommentVO> comments(Long postId) {
        Long me = SecurityUtils.getUserId();
        List<RunSocialComment> list = commentMapper.selectList(new LambdaQueryWrapper<RunSocialComment>()
                .eq(RunSocialComment::getPostId, postId)
                .orderByAsc(RunSocialComment::getCreateTime));
        List<SocialCommentVO> out = new ArrayList<>();
        for (RunSocialComment c : list) {
            out.add(toCommentVO(c, me));
        }
        return out;
    }

    @Override
    public SocialCommentVO addComment(Long postId, SocialCommentForm form) {
        Long me = SecurityUtils.getUserId();
        RunSocialPost p = postMapper.selectById(postId);
        if (p == null) {
            throw new BusinessException("动态不存在");
        }
        String content = form.getContent() == null ? "" : form.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException("评论内容不能为空");
        }
        if (content.length() > 300) {
            throw new BusinessException("评论不能超过 300 字");
        }
        RunSocialComment c = new RunSocialComment();
        c.setPostId(postId);
        c.setUserId(me);
        c.setContent(content);
        commentMapper.insert(c);
        long count = commentMapper.selectCount(new LambdaQueryWrapper<RunSocialComment>()
                .eq(RunSocialComment::getPostId, postId));
        p.setCommentCount((int) count);
        postMapper.updateById(p);
        return toCommentVO(c, me);
    }

    @Override
    public List<RunnerVO> runners() {
        Long me = SecurityUtils.getUserId();
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, 1));
        Set<Long> following = new HashSet<>(followingIds(me));

        LocalDateTime weekStart = LocalDate.now().minusDays(6).atStartOfDay();
        List<RunRecord> records = recordMapper.selectList(new LambdaQueryWrapper<RunRecord>());
        Map<Long, long[]> stat = new HashMap<>();
        for (RunRecord r : records) {
            if (r.getUserId() == null) {
                continue;
            }
            long[] s = stat.computeIfAbsent(r.getUserId(), k -> new long[3]);
            int d = r.getDistanceM() == null ? 0 : r.getDistanceM();
            s[0] += d;
            s[1] += 1;
            if (r.getStartTime() != null && !r.getStartTime().isBefore(weekStart)) {
                s[2] += d;
            }
        }
        List<RunnerVO> out = new ArrayList<>();
        for (SysUser u : users) {
            RunnerVO vo = new RunnerVO();
            vo.setUserId(u.getId());
            vo.setNickname(u.getNickname());
            vo.setAvatar(u.getAvatar());
            long[] s = stat.getOrDefault(u.getId(), new long[3]);
            vo.setTotalKm(km(s[0]));
            vo.setTotalRuns((int) s[1]);
            vo.setWeekKm(km(s[2]));
            vo.setWeekRuns(s[2] > 0 ? countWeekRuns(records, u.getId(), weekStart) : 0);
            vo.setFollowing(following.contains(u.getId()));
            vo.setMine(me.equals(u.getId()));
            out.add(vo);
        }
        out.sort((a, b) -> b.getWeekKm().compareTo(a.getWeekKm()));
        return out;
    }

    @Override
    public Map<String, Object> toggleFollow(Long userId) {
        Long me = SecurityUtils.getUserId();
        if (me.equals(userId)) {
            throw new BusinessException("不能关注自己");
        }
        RunUserFollow exist = followMapper.selectOne(new LambdaQueryWrapper<RunUserFollow>()
                .eq(RunUserFollow::getUserId, me).eq(RunUserFollow::getFollowUserId, userId).last("limit 1"));
        boolean following;
        if (exist != null) {
            followMapper.deleteById(exist.getId());
            following = false;
        } else {
            RunUserFollow f = new RunUserFollow();
            f.setUserId(me);
            f.setFollowUserId(userId);
            followMapper.insert(f);
            following = true;
        }
        Map<String, Object> out = new HashMap<>();
        out.put("following", following);
        return out;
    }

    // ---------------- helpers ----------------

    private int countWeekRuns(List<RunRecord> records, Long userId, LocalDateTime weekStart) {
        int n = 0;
        for (RunRecord r : records) {
            if (userId.equals(r.getUserId()) && r.getStartTime() != null && !r.getStartTime().isBefore(weekStart)) {
                n++;
            }
        }
        return n;
    }

    private List<Long> followingIds(Long me) {
        List<RunUserFollow> fs = followMapper.selectList(new LambdaQueryWrapper<RunUserFollow>()
                .eq(RunUserFollow::getUserId, me));
        List<Long> ids = new ArrayList<>();
        for (RunUserFollow f : fs) {
            ids.add(f.getFollowUserId());
        }
        return ids;
    }

    private SocialPostVO toPostVO(RunSocialPost p, Long me, boolean withComments) {
        SocialPostVO vo = new SocialPostVO();
        vo.setId(p.getId());
        vo.setUserId(p.getUserId());
        SysUser u = userMapper.selectById(p.getUserId());
        if (u != null) {
            vo.setNickname(u.getNickname());
            vo.setAvatar(u.getAvatar());
        }
        vo.setContent(p.getContent());
        vo.setRecordId(p.getRecordId());
        vo.setLikeCount(p.getLikeCount());
        vo.setCommentCount(p.getCommentCount());
        vo.setCreateTime(p.getCreateTime());
        vo.setMine(me.equals(p.getUserId()));
        vo.setLiked(likeMapper.selectCount(new LambdaQueryWrapper<RunSocialLike>()
                .eq(RunSocialLike::getPostId, p.getId()).eq(RunSocialLike::getUserId, me)) > 0);
        if (p.getRecordId() != null) {
            RunRecord r = recordMapper.selectById(p.getRecordId());
            if (r != null) {
                vo.setRecord(toRecordCard(r));
            }
        }
        if (withComments) {
            List<RunSocialComment> cs = commentMapper.selectList(new LambdaQueryWrapper<RunSocialComment>()
                    .eq(RunSocialComment::getPostId, p.getId())
                    .orderByAsc(RunSocialComment::getCreateTime));
            List<SocialCommentVO> cvs = new ArrayList<>();
            for (RunSocialComment c : cs) {
                cvs.add(toCommentVO(c, me));
            }
            vo.setComments(cvs);
        }
        return vo;
    }

    private RunRecordVO toRecordCard(RunRecord r) {
        RunRecordVO v = new RunRecordVO();
        v.setId(r.getId());
        v.setTitle(r.getTitle());
        v.setStartTime(r.getStartTime());
        v.setDurationS(r.getDurationS());
        v.setDistanceM(r.getDistanceM());
        v.setAvgHr(r.getAvgHr());
        v.setMaxHr(r.getMaxHr());
        v.setElevationGain(r.getElevationGain());
        v.setCalories(r.getCalories());
        if (r.getDistanceM() != null && r.getDistanceM() > 0 && r.getDurationS() != null) {
            v.setAvgPace((int) Math.round(r.getDurationS() * 1000.0 / r.getDistanceM()));
        }
        return v;
    }

    private SocialCommentVO toCommentVO(RunSocialComment c, Long me) {
        SocialCommentVO v = new SocialCommentVO();
        v.setId(c.getId());
        v.setPostId(c.getPostId());
        v.setUserId(c.getUserId());
        v.setContent(c.getContent());
        v.setCreateTime(c.getCreateTime());
        v.setMine(me.equals(c.getUserId()));
        SysUser u = userMapper.selectById(c.getUserId());
        if (u != null) {
            v.setNickname(u.getNickname());
            v.setAvatar(u.getAvatar());
        }
        return v;
    }

    private BigDecimal km(long meters) {
        return BigDecimal.valueOf(meters).divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
    }
}
