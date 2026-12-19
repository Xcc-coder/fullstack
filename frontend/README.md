# miniShop 分类调试前端

这是 `D:\miniShop` 的 Vue 3 + Vite 页面。登录页在 `/login`，分类页在 `/`，商品页在 `/products`，用户管理在 `/users`，角色管理在 `/roles`。

## 安装依赖

```bash
cd D:\miniShop\frontend
npm install
```

## 用户自己启动

前端页面地址是 **http://localhost:5173**，不是 8080。
8080 是 IDEA 里的后端接口。浏览器如果打开一个没有进程在听的端口，就会看到 `ERR_CONNECTION_REFUSED`。

1. 先在 IDEA 里运行 `MiniShopApplication`。
2. 再开一个终端：

```bash
cd D:\miniShop\frontend
npm run dev
```

3. 浏览器打开：
   - 登录：`http://localhost:5173/login`
   - 分类：`http://localhost:5173/`
   - 商品列表、详情、新增、修改和删除：`http://localhost:5173/products`
   - 用户管理：`http://localhost:5173/users`
   - 角色管理：`http://localhost:5173/roles`
   - 或把上面的 localhost 换成 `127.0.0.1`
   - 未登录访问分类页或商品页，会先跳到登录页

开发服务器配置了 `host: true`，这两个地址都可以。

## 代理说明

axios 的 `baseURL` 是相对路径 `/api`。
`vite.config.js` 把 `/api` 转到 `http://localhost:8080`。
因此页面请求 `/api/categories/list`、`/api/products/list`、`/api/products/get`、`/api/products/create`、`/api/products/update`、`/api/products/delete` 时，实际打到后端 8080。
分类接口：GET list/get，POST create/update/delete。商品目前有 GET /api/products/list、GET /api/products/get、POST /api/products/create、POST /api/products/update、POST /api/products/delete。前端不再调用 PUT、DELETE。
业务接口统一返回 `{ code, message, data }`。成功 `code=200`。axios 拦截器在成功时把 `data` 交给页面，失败时抛出 `message`。
商品列表分页：`GET /api/products/list?page=1&size=10`。可加 `keyword` 按商品名搜索。`data` 为 `{ records, total, page, size }`。每条商品带 `categoryName`。分类列表仍返回全量。分类下还有商品时，删除分类会返回 400。
登录：`POST /api/auth/login`。成功后前端保存 token，后续请求带 `Authorization: Bearer ...`。分类和商品接口，包括列表，都需要登录。
退出：顶栏点「退出」会 `POST /api/auth/logout`。后端把当前 token 的 jti 写入 Redis 黑名单后，再用这张 token 会 401。请确认 Redis 已启动。
用户管理：`GET /api/users/list`，新增 `POST /api/users/create`。角色管理：`GET /api/roles/list`。权限点只读：`GET /api/permissions/list`。
改完后端后，需要在 IDEA 里重启 MiniShopApplication，再刷新前端页面。先在 Navicat 执行 `sql/user.sql` 和 `sql/seed-user.sql`。用户和角色管理还需要执行 `sql/seed-user-role-admin.sql`，然后让 admin 重新登录。

## 编译校验

```bash
cd D:\miniShop\frontend
npm run build
```
