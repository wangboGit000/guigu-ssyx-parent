package com.atguigu.ssyx.acl.service.impl;

import com.atguigu.ssyx.acl.mapper.PermissionMapper;
import com.atguigu.ssyx.acl.service.PermissionService;
import com.atguigu.ssyx.model.acl.Permission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PermissionServiceImpl extends ServiceImpl<PermissionMapper, Permission> implements PermissionService {

    //查询所有菜单
    @Override
    public List<Permission> queryAllPermission() {
        //调用mp, 查询所有菜单
        List<Permission> allPermissionList = baseMapper.selectList(null);
        //创建最终要返回的菜单集合
        List<Permission> resultList = new ArrayList<>();

        //遍历菜单, 找到那个跟节点(根节点菜单只有一个)
        for (Permission permission : allPermissionList) {
            //如果当前节点的pid是0, 表示根节点
            if (permission.getPid() == 0) {
                //设置当前层级为1
                permission.setLevel(1);

                //进入递归, 将当前根节点放入最终集合(这个根节点会保存一系列层级节点, 类似二叉树的根节点)
                resultList.add(this.findChildren(permission, allPermissionList));
            }
        }

        //返回最终集合
        return resultList;
    }

    //递归, 找到根节点下所有子节点
    private Permission findChildren(Permission permission, List<Permission> allPermissionList) {
        //下一层的节点所有层级都和只和当前节点层级有关
        //获取下层节点层级: 当前节点的层级 + 1
        Integer currentLevel = permission.getLevel();
        //设置当前节点子节点集合
        permission.setChildren(new ArrayList<Permission>());

        //找到下一层的节点
        for (Permission it : allPermissionList) {
            //如果节点的pid和当前节点的id相等, 说明该节点就是当前节点的下层节点
            if (it.getPid().longValue() == permission.getId().longValue()) {
                //设置该子节点的层级
                it.setLevel(currentLevel);

                //将这个子节点放入当前节点, 并开始新的递归
                permission.getChildren().add(this.findChildren(it, allPermissionList));
            }
        }

        //将当前节点返回
        return permission;
    }

    //删除当前菜单和它的子菜单
    @Override
    public boolean removeChildById(Long id) {
        //创建需要删除的当前菜单的集合
        List<Long> tempList = new ArrayList<>();
        //创建最终需要删除的菜单集合
        List<Long> resultList = new ArrayList<>();
        //将当前菜单id放入集合
        tempList.add(id);

        //递归, 循环的将需要删除的菜单找出, 并放入resultList
        this.getAllPermissionId(tempList, resultList);

        //创建mp条件对象
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        //设置要删除的字段
        wrapper.in(Permission::getId, resultList);

        //调用mp, 删除sql
        int count = baseMapper.delete(wrapper);

        //返回操作结果
        return count > 0;
    }

    //递归, 找到所有要删除的子菜单
    private void getAllPermissionId(List<Long> tempList, List<Long> resultList) {
        //将临时集合所有元素, 放入最终集合(第一次传来的id, 也需要把它删掉)
        resultList.addAll(tempList);

        //创建mp条件对象
        LambdaQueryWrapper<Permission> wrapper = new LambdaQueryWrapper<>();
        //设置查询字段和查询条件
        wrapper.select(Permission::getId)
                .in(Permission::getPid, tempList);

        //调用mp查询sql, 得到的sql放入list集合(查不到的时候list是一个空的集合)
        List<Long> list = this.listObjs(wrapper, obj -> (Long) obj);
        //如果list是空的, 终止本次递归
        if (list.isEmpty()) return;

        //否则继续递归
        this.getAllPermissionId(list, resultList);
    }}
