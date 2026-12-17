import { useCurrentUser, useLogout } from "../api/session";
import { UserMenu } from "./UserMenu";

type AccountMenuProps = {
  onSignedOut: () => void;
};

/** Container: the signed-in user's menu with a working sign-out. */
export function AccountMenu({ onSignedOut }: AccountMenuProps) {
  const currentUser = useCurrentUser();
  const logout = useLogout();

  if (!currentUser.data) {
    return null;
  }
  return (
    <UserMenu
      user={currentUser.data}
      onSignOut={() => {
        logout.mutate(undefined, { onSettled: onSignedOut });
      }}
    />
  );
}
