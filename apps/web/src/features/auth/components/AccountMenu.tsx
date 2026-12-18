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
        // The promise settles even if this component has re-rendered away (signing out clears every
        // cached query); a per-call onSettled would then be skipped and the user left on the page.
        void logout
          .mutateAsync()
          .catch(() => undefined)
          .finally(onSignedOut);
      }}
    />
  );
}
